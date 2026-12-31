CREATE TABLE mishandled_cases (
  id               bigserial PRIMARY KEY,
  tag_number       text NOT NULL,
  missed_flight_no text NOT NULL,
  location         text NOT NULL,
  status           text NOT NULL,     -- OPEN, AGENT_RUNNING, PENDING_APPROVAL, APPROVED, REJECTED, AGENT_FAILED
  detected_at      timestamptz NOT NULL,
  version          bigint NOT NULL DEFAULT 0,
  CONSTRAINT one_case_per_misconnect UNIQUE (tag_number, missed_flight_no)
);

CREATE TABLE recovery_plans (
  id                bigserial PRIMARY KEY,
  case_id           bigint NOT NULL REFERENCES mishandled_cases,
  new_flight_no     text NOT NULL,
  delivery_option   text NOT NULL,
  passenger_message text NOT NULL,
  reasoning         text NOT NULL,
  confidence        text NOT NULL,
  status            text NOT NULL,    -- PENDING_APPROVAL, APPROVED, REJECTED, SUPERSEDED
  decided_by        text,
  decided_at        timestamptz,
  decision_note     text,
  created_at        timestamptz NOT NULL DEFAULT now(),
  version           bigint NOT NULL DEFAULT 0
);
-- at most one plan waiting for approval per case
CREATE UNIQUE INDEX one_pending_plan ON recovery_plans (case_id) WHERE status = 'PENDING_APPROVAL';

CREATE TABLE notifications (
  id         bigserial PRIMARY KEY,
  case_id    bigint NOT NULL REFERENCES mishandled_cases,
  pnr        text NOT NULL,
  channel    text NOT NULL,
  body       text NOT NULL,
  created_at timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE agent_runs (
  id            bigserial PRIMARY KEY,
  agent         text NOT NULL,
  case_ref      text NOT NULL,
  model         text NOT NULL,
  status        text NOT NULL,        -- RUNNING, COMPLETED, MAX_TURNS, ERROR
  final_text    text,
  input_tokens  bigint NOT NULL DEFAULT 0,
  output_tokens bigint NOT NULL DEFAULT 0,
  started_at    timestamptz NOT NULL DEFAULT now(),
  finished_at   timestamptz
);
CREATE INDEX agent_runs_case_idx ON agent_runs (case_ref);

CREATE TABLE agent_steps (
  id          bigserial PRIMARY KEY,
  run_id      bigint NOT NULL REFERENCES agent_runs,
  turn        int NOT NULL,
  tool_name   text NOT NULL,
  input_json  text NOT NULL,
  output_json text NOT NULL,
  is_error    boolean NOT NULL,
  duration_ms bigint NOT NULL,
  created_at  timestamptz NOT NULL DEFAULT now()
);
