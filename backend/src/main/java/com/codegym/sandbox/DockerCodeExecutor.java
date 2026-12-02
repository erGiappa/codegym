package com.codegym.sandbox;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Esecuzione in un container Docker usa-e-getta, con queste restrizioni:
 * nessuna rete, filesystem di root in sola lettura, tmpfs noexec, nessuna capability,
 * no-new-privileges, utente non root, limiti di memoria, CPU e numero di processi.
 * Il sorgente viaggia su stdin: nessun file dell'host viene montato nel container.
 * Al massimo `concurrency` container alla volta; gli altri aspettano in coda.
 */
@Component
public class DockerCodeExecutor implements CodeExecutor {

    private static final Logger log = LoggerFactory.getLogger(DockerCodeExecutor.class);

    static final int MAX_SOURCE_BYTES = 40_000;
    static final int MAX_CASES = 20;
    /** Il runner limita ogni test case a 10 s: il budget totale copre i casi più un margine per compilazione. */
    static final long BASE_BUDGET_SECONDS = 30;
    static final long PER_CASE_BUDGET_SECONDS = 11;
    private static final int MAX_FRAME_BYTES = 1_000_000;

    private final SandboxProperties props;
    private final Semaphore slots;
    private final ScheduledExecutorService killer = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "sandbox-killer");
        t.setDaemon(true);
        return t;
    });

    public DockerCodeExecutor(SandboxProperties props) {
        this.props = props;
        this.slots = new Semaphore(props.concurrency(), true);
    }

    @Override
    public ExecutionResult execute(String source, List<String> stdinPerCase) {
        byte[] src = source.getBytes(UTF_8);
        if (src.length > MAX_SOURCE_BYTES || stdinPerCase.size() > MAX_CASES) {
            throw new IllegalArgumentException("Sorgente o numero di test case oltre i limiti");
        }
        try {
            if (!slots.tryAcquire(props.queueWait().toMillis(), TimeUnit.MILLISECONDS)) {
                throw new SandboxBusyException();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SandboxBusyException();
        }
        try {
            return runContainer(src, stdinPerCase);
        } finally {
            slots.release();
        }
    }

    private ExecutionResult runContainer(byte[] src, List<String> stdinPerCase) {
        String name = "cg-sbx-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        List<String> cmd = new ArrayList<>(List.of(
                props.dockerCommand(), "run", "-i", "--rm", "--name", name,
                "--network", "none",
                "--read-only",
                "--tmpfs", "/work:rw,noexec,nosuid,nodev,size=64m,uid=10001,gid=10001,mode=0700",
                "--tmpfs", "/tmp:rw,noexec,nosuid,nodev,size=16m,uid=10001,gid=10001,mode=1777",
                "--cap-drop", "ALL",
                "--security-opt", "no-new-privileges",
                "--user", "10001:10001",
                "--memory", "768m", "--memory-swap", "768m",
                "--cpus", "1",
                "--pids-limit", "256",
                props.image()));

        Process process;
        try {
            process = new ProcessBuilder(cmd).start();
        } catch (IOException e) {
            throw new SandboxUnavailableException("Docker non raggiungibile dal backend", e);
        }

        // stderr del client Docker: serve solo per la diagnostica nel log.
        StringBuilder stderr = new StringBuilder();
        Thread errReader = new Thread(() -> {
            try (InputStream es = process.getErrorStream()) {
                stderr.append(new String(es.readNBytes(4_000), UTF_8));
            } catch (IOException ignored) {
                // Il processo è terminato: nulla da leggere.
            }
        });
        errReader.setDaemon(true);
        errReader.start();

        AtomicBoolean killedForTimeout = new AtomicBoolean(false);
        long budget = BASE_BUDGET_SECONDS + PER_CASE_BUDGET_SECONDS * stdinPerCase.size();
        ScheduledFuture<?> watchdog = killer.schedule(() -> {
            killedForTimeout.set(true);
            killContainer(name);
            process.destroyForcibly();
        }, budget, TimeUnit.SECONDS);

        try {
            DataOutputStream out = new DataOutputStream(new BufferedOutputStream(process.getOutputStream()));
            try {
                writeFrame(out, src);
                out.writeInt(stdinPerCase.size());
                for (String stdin : stdinPerCase) {
                    writeFrame(out, stdin.getBytes(UTF_8));
                }
                out.flush();
                out.close();
            } catch (IOException ignored) {
                // Se il container non parte, la lettura sotto fallisce con un errore più chiaro.
            }
            return readResult(new DataInputStream(process.getInputStream()));
        } catch (IOException e) {
            String reason = killedForTimeout.get()
                    ? "Tempo massimo di esecuzione superato"
                    : "Esecuzione della sandbox non riuscita";
            log.warn("Sandbox {} fallita (timeout={}): {}", name, killedForTimeout.get(), stderr.toString().strip());
            throw new SandboxUnavailableException(reason, e);
        } finally {
            watchdog.cancel(false);
            killContainer(name);
            process.destroyForcibly();
            try {
                errReader.join(2_000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private ExecutionResult readResult(DataInputStream in) throws IOException {
        int compileExit = in.readInt();
        String compileOutput = readString(in);
        int n = in.readInt();
        if (n < 0 || n > MAX_CASES) {
            throw new EOFException("Risposta della sandbox non valida");
        }
        List<ExecutionResult.CaseOutput> cases = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            int exit = in.readInt();
            boolean timedOut = in.readBoolean();
            boolean truncated = in.readBoolean();
            cases.add(new ExecutionResult.CaseOutput(exit, timedOut, truncated, readString(in)));
        }
        return new ExecutionResult(compileExit, compileOutput, cases);
    }

    private void killContainer(String name) {
        try {
            Process k = new ProcessBuilder(props.dockerCommand(), "kill", name)
                    .redirectErrorStream(true)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .start();
            k.waitFor(10, TimeUnit.SECONDS);
        } catch (IOException e) {
            log.warn("Impossibile fermare il container {}", name, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void writeFrame(DataOutputStream out, byte[] bytes) throws IOException {
        out.writeInt(bytes.length);
        out.write(bytes);
    }

    private static String readString(DataInputStream in) throws IOException {
        int len = in.readInt();
        if (len < 0 || len > MAX_FRAME_BYTES) {
            throw new EOFException("Frame non valido dalla sandbox");
        }
        return new String(in.readNBytes(len), UTF_8);
    }
}
