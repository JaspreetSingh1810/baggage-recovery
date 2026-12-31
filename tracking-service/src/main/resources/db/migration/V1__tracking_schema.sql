CREATE TABLE flights (
  flight_no           text PRIMARY KEY,
  origin              text NOT NULL,
  destination         text NOT NULL,
  scheduled_departure timestamptz NOT NULL,
  scheduled_arrival   timestamptz NOT NULL,
  status              text NOT NULL            -- SCHEDULED, DEPARTED, ARRIVED, CANCELLED
);

CREATE TABLE passengers (
  pnr          text PRIMARY KEY,
  full_name    text NOT NULL,
  email        text NOT NULL,
  tier         text NOT NULL,                   -- GOLD, SILVER, BASIC
  home_address text
);

CREATE TABLE bags (
  tag_number        text PRIMARY KEY,
  pnr               text NOT NULL REFERENCES passengers,
  final_destination text NOT NULL,
  status            text NOT NULL,              -- CHECKED_IN, LOADED, IN_TRANSIT, MISCONNECTED, REROUTED, ARRIVED
  last_location     text NOT NULL,
  weight_kg         numeric(5,1) NOT NULL
);

CREATE TABLE bag_legs (
  id         bigserial PRIMARY KEY,
  tag_number text NOT NULL REFERENCES bags,
  leg_order  int  NOT NULL,
  flight_no  text NOT NULL REFERENCES flights
);
CREATE INDEX bag_legs_flight_idx ON bag_legs (flight_no);

CREATE TABLE scan_events (
  id         bigserial PRIMARY KEY,
  tag_number text NOT NULL REFERENCES bags,
  scan_type  text NOT NULL,                     -- CHECKIN, LOADED, ARRIVED, SORTED
  location   text NOT NULL,
  flight_no  text,
  scanned_at timestamptz NOT NULL
);
CREATE INDEX scan_events_tag_idx ON scan_events (tag_number, scanned_at);
