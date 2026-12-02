package com.codegym.sandbox;

import java.util.List;

/** Esito grezzo dell'esecuzione. `cases` è vuoto se la compilazione è fallita. */
public record ExecutionResult(int compileExitCode, String compileOutput, List<CaseOutput> cases) {

    public boolean compiled() {
        return compileExitCode == 0;
    }

    /** exitCode -1 = timeout. `output` è già troncato a un limite fisso dal runner. */
    public record CaseOutput(int exitCode, boolean timedOut, boolean truncated, String output) {
    }
}
