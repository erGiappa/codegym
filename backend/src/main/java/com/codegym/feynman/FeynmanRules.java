package com.codegym.feynman;

/** Regola deterministica di superamento: un punteggio sufficiente basta a passare la sessione. */
public final class FeynmanRules {

    /** Punteggio minimo (0–100) perché una spiegazione sia considerata superata. */
    public static final int PASS_SCORE = 80;

    private FeynmanRules() {
    }

    public static boolean passed(int score) {
        return score >= PASS_SCORE;
    }
}
