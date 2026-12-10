-- Fase 6: proposte AI. Il coach non scrive mai su contenuti o progressi: propone, e l'admin approva o rifiuta.
-- All'approvazione la modifica passa dai servizi CRUD normali (ExerciseService, CatalogService, ProgressService).

CREATE TABLE ai_proposal (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    kind         VARCHAR(30)  NOT NULL CHECK (kind IN ('EXERCISE_CREATE', 'LESSON_EDIT', 'PROGRESS_MASTERED')),
    status       VARCHAR(20)  NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    topic_id     BIGINT       NOT NULL REFERENCES topic (id) ON DELETE CASCADE,
    -- Per LESSON_EDIT: id della lezione e versione al momento della proposta (optimistic locking all'approvazione).
    target_id    BIGINT,
    base_version BIGINT,
    label        VARCHAR(200) NOT NULL,
    reason       VARCHAR(500) NOT NULL,
    payload      TEXT         NOT NULL,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    decided_at   TIMESTAMPTZ
);
CREATE INDEX idx_ai_proposal_status ON ai_proposal (status, id);
CREATE INDEX idx_ai_proposal_target ON ai_proposal (kind, status, target_id);

-- Conferma dell'admin: l'argomento risulta MASTERED anche se le regole deterministiche non lo prevedono.
ALTER TABLE topic_progress ADD COLUMN mastered_confirmed BOOLEAN NOT NULL DEFAULT FALSE;
