-- Fase 3: avanzamento per argomento. `status` è ricalcolato dalle regole in ProgressRules
-- ogni volta che cambiano lo studio o gli esercizi/submission dell'argomento.
-- Un argomento senza riga ha implicitamente stato NOT_STARTED.

CREATE TABLE topic_progress (
    topic_id   BIGINT      PRIMARY KEY REFERENCES topic (id) ON DELETE CASCADE,
    status     VARCHAR(20) NOT NULL,
    studied_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_topic_progress_updated ON topic_progress (updated_at DESC);
