package com.codegym.progress;

/**
 * Regole deterministiche degli stati. Funzione pura: stesso input, stesso stato.
 *
 * <ul>
 *   <li>MASTERED: argomento studiato, tutti gli esercizi superati almeno una volta e una sessione Feynman superata.</li>
 *   <li>PRACTICED: almeno un esercizio superato (anche senza aver studiato o con esercizi ancora aperti).</li>
 *   <li>STUDYING: argomento studiato (lezione aperta) ma nessun esercizio superato.</li>
 *   <li>NOT_STARTED: nessuna delle condizioni precedenti.</li>
 * </ul>
 *
 */
public final class ProgressRules {

    private ProgressRules() {
    }

    /**
     * @param studied       true se almeno una lezione dell'argomento è stata aperta
     * @param exerciseCount numero di esercizi dell'argomento
     * @param solvedCount   numero di esercizi dell'argomento con almeno una submission PASSED (≤ exerciseCount)
     * @param feynmanPassed true se l'argomento ha almeno una sessione Feynman superata
     */
    public static TopicStatus status(boolean studied, int exerciseCount, int solvedCount, boolean feynmanPassed) {
        if (solvedCount < 0 || exerciseCount < 0) {
            throw new IllegalArgumentException(
                    "Conteggi negativi: esercizi=" + exerciseCount + ", superati=" + solvedCount);
        }
        boolean allSolved = exerciseCount > 0 && solvedCount == exerciseCount;
        if (allSolved && studied && feynmanPassed) {
            return TopicStatus.MASTERED;
        }
        if (solvedCount > 0) {
            return TopicStatus.PRACTICED;
        }
        if (studied) {
            return TopicStatus.STUDYING;
        }
        return TopicStatus.NOT_STARTED;
    }
}
