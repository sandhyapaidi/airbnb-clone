CREATE TABLE room_gate(room_id bigint PRIMARY KEY,hotel_id bigint NOT NULL);
CREATE TABLE reservation(booking_id bigint PRIMARY KEY,hotel_id bigint NOT NULL,room_id bigint NOT NULL,check_in date NOT NULL,check_out date NOT NULL,rooms integer NOT NULL CHECK(rooms>0),status varchar(30) NOT NULL,amount numeric(14,2),expires_at timestamptz NOT NULL);
CREATE INDEX reservation_expiry ON reservation(expires_at) WHERE status='HELD';
