-- Fase 5: AI Learning Coach. Una conversazione per argomento. I messaggi conservano solo i turni
-- utente/assistente: i risultati dei tool vengono riletti dal database a ogni turno, non storicizzati.
-- La memoria dell'apprendente raccoglie note brevi scritte dal coach dopo ogni turno (topic_id NULL = generale).

CREATE TABLE coach_conversation (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    topic_id   BIGINT      NOT NULL UNIQUE REFERENCES topic (id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE coach_message (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    conversation_id BIGINT      NOT NULL REFERENCES coach_conversation (id) ON DELETE CASCADE,
    role            VARCHAR(20) NOT NULL CHECK (role IN ('USER', 'ASSISTANT')),
    content         TEXT        NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_coach_message_conversation ON coach_message (conversation_id, id);

CREATE TABLE learner_memory (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    topic_id   BIGINT REFERENCES topic (id) ON DELETE CASCADE,
    note       VARCHAR(500) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_learner_memory_topic ON learner_memory (topic_id, id);
