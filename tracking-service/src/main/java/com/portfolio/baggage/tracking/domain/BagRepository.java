package com.portfolio.baggage.tracking.domain;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Plain SQL on purpose: these are read-heavy queries over joins, where JdbcClient is clearer than JPA. */
@Repository
public class BagRepository {

    private final JdbcClient jdbc;

    public BagRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Bag> bag(String tag) {
        return jdbc.sql("SELECT * FROM bags WHERE tag_number = :tag")
                .param("tag", tag).query(Bag.class).optional();
    }

    public Optional<Passenger> passenger(String pnr) {
        return jdbc.sql("SELECT * FROM passengers WHERE pnr = :pnr")
                .param("pnr", pnr).query(Passenger.class).optional();
    }

    public Optional<Flight> flight(String flightNo) {
        return jdbc.sql("SELECT * FROM flights WHERE flight_no = :no")
                .param("no", flightNo).query(Flight.class).optional();
    }

    public List<LegView> legs(String tag) {
        return jdbc.sql("""
                SELECT l.leg_order, f.flight_no, f.origin, f.destination, f.scheduled_departure, f.status
                FROM bag_legs l JOIN flights f ON f.flight_no = l.flight_no
                WHERE l.tag_number = :tag ORDER BY l.leg_order""")
                .param("tag", tag).query(LegView.class).list();
    }

    public List<ScanEvent> scans(String tag) {
        return jdbc.sql("""
                SELECT scan_type, location, flight_no, scanned_at FROM scan_events
                WHERE tag_number = :tag ORDER BY scanned_at""")
                .param("tag", tag).query(ScanEvent.class).list();
    }

    /** All flights on a route that have not left yet, cancelled ones included, so callers see the full picture. */
    public List<Flight> upcomingFlights(String origin, String destination) {
        return jdbc.sql("""
                SELECT * FROM flights
                WHERE origin = :origin AND destination = :dest AND scheduled_departure > now()
                ORDER BY scheduled_departure LIMIT 10""")
                .param("origin", origin).param("dest", destination)
                .query(Flight.class).list();
    }

    /** Bags booked on a flight that never got a LOADED scan for it. */
    public List<String> bagsWithoutLoadScan(String flightNo) {
        return jdbc.sql("""
                SELECT l.tag_number FROM bag_legs l
                WHERE l.flight_no = :no
                  AND NOT EXISTS (SELECT 1 FROM scan_events s
                                  WHERE s.tag_number = l.tag_number
                                    AND s.flight_no = :no AND s.scan_type = 'LOADED')""")
                .param("no", flightNo).query(String.class).list();
    }

    public void addScan(String tag, String type, String location, String flightNo, OffsetDateTime at) {
        jdbc.sql("""
                INSERT INTO scan_events (tag_number, scan_type, location, flight_no, scanned_at)
                VALUES (:tag, :type, :loc, :flight, :at)""")
                .param("tag", tag).param("type", type).param("loc", location)
                .param("flight", flightNo).param("at", at)
                .update();
    }

    public void updateBag(String tag, String status, String location) {
        jdbc.sql("UPDATE bags SET status = :status, last_location = :loc WHERE tag_number = :tag")
                .param("status", status).param("loc", location).param("tag", tag).update();
    }

    /**
     * Marks a bag as misconnected only once. Returns false if it was already handled, so a replayed
     * flight event never raises a second alarm.
     */
    public boolean markMisconnected(String tag, String location) {
        return jdbc.sql("""
                UPDATE bags SET status = 'MISCONNECTED', last_location = :loc
                WHERE tag_number = :tag AND status NOT IN ('MISCONNECTED', 'REROUTED')""")
                .param("loc", location).param("tag", tag).update() == 1;
    }

    public void setFlightStatus(String flightNo, String status) {
        jdbc.sql("UPDATE flights SET status = :status WHERE flight_no = :no")
                .param("status", status).param("no", flightNo).update();
    }

    /** Moves the bag's leg from one flight to another. Returns false if no leg was on the old flight. */
    public boolean moveLeg(String tag, String oldFlight, String newFlight) {
        return jdbc.sql("""
                UPDATE bag_legs SET flight_no = :newFlight
                WHERE tag_number = :tag AND flight_no = :oldFlight""")
                .param("newFlight", newFlight).param("tag", tag).param("oldFlight", oldFlight)
                .update() == 1;
    }

    public boolean hasLegOn(String tag, String flightNo) {
        return jdbc.sql("SELECT count(*) FROM bag_legs WHERE tag_number = :tag AND flight_no = :no")
                .param("tag", tag).param("no", flightNo).query(Long.class).single() > 0;
    }
}
