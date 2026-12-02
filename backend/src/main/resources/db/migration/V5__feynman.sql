-- Fase 4: sessioni del metodo Feynman. Una sessione raccoglie le spiegazioni (tentativi) di un argomento;
-- ogni tentativo è valutato dal modello locale e conserva la valutazione come JSON.
-- La sessione è PASSED quando un tentativo raggiunge la soglia (vedi FeynmanRules).

CREATE TABLE feynman_session (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    topic_id   BIGINT      NOT NULL REFERENCES topic (id) ON DELETE CASCADE,
    status     VARCHAR(20) NOT NULL,
    best_score INT,
    passed_at  TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_feynman_session_topic ON feynman_session (topic_id, status, id);
CREATE INDEX idx_feynman_session_status_updated ON feynman_session (status, updated_at DESC);

CREATE TABLE feynman_attempt (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    session_id  BIGINT NOT NULL REFERENCES feynman_session (id) ON DELETE CASCADE,
    sort_order  INT    NOT NULL,
    explanation TEXT   NOT NULL,
    score       INT    NOT NULL,
    evaluation  TEXT   NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_feynman_attempt_session ON feynman_attempt (session_id, sort_order);
