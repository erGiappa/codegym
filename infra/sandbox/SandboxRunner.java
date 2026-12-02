import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;

/**
 * Runner eseguito DENTRO il container della sandbox (vedi Dockerfile).
 *
 * Protocollo su stdin (tutti gli interi sono big-endian, le stringhe sono frame di byte UTF-8):
 *   frame(sorgente Main.java), int n, n × frame(input di ogni test case)
 * Protocollo su stdout:
 *   int exitCompilazione, frame(messaggi di compilazione),
 *   int n, n × [int exit, boolean timedOut, boolean truncated, frame(output)]
 *
 * Il runner non riceve né i risultati attesi: il confronto avviene nel backend.
 * Il codice utente gira in un processo JVM figlio, con timeout e output troncato.
 */
public final class SandboxRunner {

    static final Path WORK = Path.of("/work");
    static final long CASE_TIMEOUT_SECONDS = 10;
    static final int OUTPUT_LIMIT_BYTES = 10_000;
    static final int COMPILE_LIMIT_CHARS = 4_000;
    static final int MAX_CASES = 20;
    static final int MAX_SOURCE_BYTES = 40_000;
    static final int MAX_INPUT_BYTES = 10_000;

    static final int TIMEOUT_EXIT = -1;

    public static void main(String[] args) throws Exception {
        DataInputStream in = new DataInputStream(System.in);
        DataOutputStream out = new DataOutputStream(new java.io.BufferedOutputStream(System.out));

        byte[] source = readFrame(in, MAX_SOURCE_BYTES);
        int n = in.readInt();
        if (n < 0 || n > MAX_CASES) {
            throw new IOException("Numero di test case non valido: " + n);
        }
        List<byte[]> inputs = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            inputs.add(readFrame(in, MAX_INPUT_BYTES));
        }

        Files.createDirectories(WORK.resolve("src"));
        Files.createDirectories(WORK.resolve("classes"));
        Path mainFile = WORK.resolve("src/Main.java");
        Files.write(mainFile, source);

        // Compilazione in-process.
        JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        int compileExit;
        String compileMessages;
        try (StandardJavaFileManager fm = compiler.getStandardFileManager(diagnostics, Locale.ITALY, StandardCharsets.UTF_8)) {
            boolean ok = compiler.getTask(null, fm, diagnostics,
                    List.of("-d", WORK.resolve("classes").toString(), "-proc:none"),
                    null, fm.getJavaFileObjects(mainFile.toFile())).call();
            compileExit = ok ? 0 : 1;
        }
        StringBuilder msg = new StringBuilder();
        for (Diagnostic<? extends JavaFileObject> d : diagnostics.getDiagnostics()) {
            if (d.getKind() == Diagnostic.Kind.ERROR) {
                msg.append("Riga ").append(d.getLineNumber()).append(": ").append(d.getMessage(Locale.ITALY)).append('\n');
            }
        }
        compileMessages = truncate(msg.toString(), COMPILE_LIMIT_CHARS);

        out.writeInt(compileExit);
        writeFrame(out, compileMessages.getBytes(StandardCharsets.UTF_8));
        out.writeInt(compileExit == 0 ? inputs.size() : 0);

        if (compileExit == 0) {
            for (byte[] input : inputs) {
                runCase(input, out);
            }
        }
        out.flush();
        // Uscita esplicita: nessun thread residuo può tenere in vita il container.
        System.exit(0);
    }

    /** Esegue un test case in un processo JVM figlio con timeout e output limitato. */
    static void runCase(byte[] input, DataOutputStream out) throws IOException {
        String javaBin = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        ProcessBuilder pb = new ProcessBuilder(javaBin,
                "-Xmx128m", "-Xss512k", "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1", "-XX:-UsePerfData",
                "-Djava.io.tmpdir=/work", "-cp", WORK.resolve("classes").toString(), "Main");
        pb.directory(WORK.toFile());
        pb.redirectErrorStream(true);
        Process p = pb.start();

        // Input del test case: scritto in un thread separato per non bloccarsi su pipe piene.
        Thread feeder = new Thread(() -> {
            try (OutputStream os = p.getOutputStream()) {
                os.write(input);
            } catch (IOException ignored) {
                // Il processo può terminare prima di leggere l'input: non è un errore.
            }
        });
        feeder.setDaemon(true);
        feeder.start();

        ExecutorService reader = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r);
            t.setDaemon(true);
            return t;
        });
        Future<Captured> captured = reader.submit(() -> readLimited(p));

        boolean timedOut = false;
        int exit;
        try {
            if (!p.waitFor(CASE_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                timedOut = true;
                p.destroyForcibly();
                p.waitFor(5, TimeUnit.SECONDS);
            }
            exit = timedOut ? TIMEOUT_EXIT : p.exitValue();
            Captured c = captured.get(5, TimeUnit.SECONDS);
            out.writeInt(exit);
            out.writeBoolean(timedOut);
            out.writeBoolean(c.truncated);
            writeFrame(out, c.bytes);
        } catch (Exception e) {
            p.destroyForcibly();
            out.writeInt(TIMEOUT_EXIT);
            out.writeBoolean(true);
            out.writeBoolean(false);
            writeFrame(out, new byte[0]);
        } finally {
            reader.shutdownNow();
        }
    }

    record Captured(byte[] bytes, boolean truncated) {
    }

    /** Legge l'output fino a EOF o fino al limite; oltre il limite termina il processo. */
    static Captured readLimited(Process p) throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        byte[] chunk = new byte[4096];
        boolean truncated = false;
        try (InputStream is = p.getInputStream()) {
            int r;
            while ((r = is.read(chunk)) != -1) {
                int room = OUTPUT_LIMIT_BYTES - buf.size();
                if (r > room) {
                    buf.write(chunk, 0, room);
                    truncated = true;
                    p.destroyForcibly();
                    break;
                }
                buf.write(chunk, 0, r);
            }
        }
        return new Captured(buf.toByteArray(), truncated);
    }

    static byte[] readFrame(DataInputStream in, int maxBytes) throws IOException {
        int len = in.readInt();
        if (len < 0 || len > maxBytes) {
            throw new IOException("Frame di dimensione non valida: " + len);
        }
        return in.readNBytes(len);
    }

    static void writeFrame(DataOutputStream out, byte[] bytes) throws IOException {
        out.writeInt(bytes.length);
        out.write(bytes);
    }

    static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max) + "\n[troncato]";
    }
}
