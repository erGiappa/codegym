package com.codegym.sandbox;

import java.util.List;

/** Esecuzione di codice Java non fidato. L'implementazione standard usa Docker. */
public interface CodeExecutor {

    /**
     * Compila `source` (classe Main) ed esegue il programma una volta per ciascun input.
     * Lancia SandboxBusyException se nessun slot si libera in tempo, SandboxUnavailableException
     * se la sandbox non risponde.
     */
    ExecutionResult execute(String source, List<String> stdinPerCase);
}
