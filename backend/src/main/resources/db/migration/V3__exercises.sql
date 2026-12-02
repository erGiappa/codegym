-- Fase 2: esercizi, test case e submission (incluse le bozze autosalvate, status DRAFT).

CREATE TABLE exercise (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    topic_id     BIGINT        NOT NULL REFERENCES topic (id) ON DELETE CASCADE,
    title        VARCHAR(200)  NOT NULL,
    statement    TEXT          NOT NULL DEFAULT '',
    starter_code TEXT          NOT NULL DEFAULT '',
    version      BIGINT        NOT NULL DEFAULT 0,
    created_at   TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX idx_exercise_topic ON exercise (topic_id);

-- Nessun vincolo UNIQUE su (exercise_id, sort_order): alla modifica le righe vecchie vengono
-- eliminate e le nuove inserite nello stesso flush, e l'ordine conta solo lato applicazione.
CREATE TABLE test_case (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    exercise_id     BIGINT  NOT NULL REFERENCES exercise (id) ON DELETE CASCADE,
    sort_order      INT     NOT NULL,
    stdin           TEXT    NOT NULL DEFAULT '',
    expected_output TEXT    NOT NULL DEFAULT ''
);
CREATE INDEX idx_test_case_exercise ON test_case (exercise_id);

CREATE TABLE submission (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    exercise_id  BIGINT       NOT NULL REFERENCES exercise (id) ON DELETE CASCADE,
    code         TEXT         NOT NULL,
    status       VARCHAR(20)  NOT NULL,
    passed_count INT,
    total_count  INT,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_submission_exercise ON submission (exercise_id, status, id);
