-- Business tables are created by Hibernate in this demo. Apply to a previous demo DB when present;
-- Hibernate creates these columns itself for a fresh database.
DO $$ BEGIN
 IF to_regclass('public.bookings') IS NOT NULL THEN
  ALTER TABLE bookings ADD COLUMN IF NOT EXISTS payment_status varchar(255) NOT NULL DEFAULT 'NOT_STARTED';
  ALTER TABLE bookings ADD COLUMN IF NOT EXISTS payment_provider varchar(255);
  -- Hibernate's generated enum CHECK from the old edition must allow the new saga states.
  ALTER TABLE bookings DROP CONSTRAINT IF EXISTS bookings_booking_status_check;
 END IF;
END $$;
