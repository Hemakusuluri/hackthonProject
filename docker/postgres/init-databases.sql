-- Create separate databases for microservices
CREATE DATABASE users_db;
CREATE DATABASE rooms_db;
CREATE DATABASE bookings_db;

-- Connect to bookings_db and enable btree_gist extension for exclusion constraint
\c bookings_db;
CREATE EXTENSION IF NOT EXISTS btree_gist;

-- Create exclusion constraint table structure / constraint for double-booking prevention
-- Note: JPA creates the 'bookings' table automatically. The exclusion constraint can be added as:
-- ALTER TABLE bookings ADD CONSTRAINT bookings_no_overlap EXCLUDE USING gist (
--     room_id WITH =,
--     daterange(check_in_date, check_out_date, '[)') WITH &&
-- ) WHERE (status = 'CONFIRMED');
