CREATE TABLE publisher_lock(id integer PRIMARY KEY);
INSERT INTO publisher_lock VALUES(1);
CREATE TABLE outbox(seq bigserial PRIMARY KEY, event_id uuid UNIQUE NOT NULL, topic varchar(150) NOT NULL,
 aggregate_key varchar(100) NOT NULL, payload text NOT NULL, sent boolean NOT NULL DEFAULT false, created_at timestamptz NOT NULL DEFAULT now());
CREATE INDEX outbox_unsent ON outbox(seq) WHERE sent=false;
CREATE TABLE inbox(event_id uuid PRIMARY KEY, received_at timestamptz NOT NULL DEFAULT now());
