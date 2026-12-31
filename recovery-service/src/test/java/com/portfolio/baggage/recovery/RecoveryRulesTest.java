package com.portfolio.baggage.recovery;

import static org.assertj.core.api.Assertions.assertThat;

import com.portfolio.baggage.recovery.cases.RecoveryRules;
import com.portfolio.baggage.recovery.tracking.FlightView;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class RecoveryRulesTest {

    static final OffsetDateTime NOW = OffsetDateTime.of(2026, 3, 1, 10, 0, 0, 0, ZoneOffset.UTC);
    static final FlightView MISSED = flight("EK201", "DXB", "JFK", -20, "DEPARTED");

    static FlightView flight(String no, String from, String to, int minutesFromNow, String status) {
        return new FlightView(no, from, to, NOW.plusMinutes(minutesFromNow), NOW.plusHours(14), status);
    }

    @Test
    void acceptsAValidPlan() {
        var result = RecoveryRules.check(MISSED, flight("EK205", "DXB", "JFK", 180, "SCHEDULED"), true,
                "COURIER_TO_ADDRESS", "Sorry, your bag 0176123456 is on EK205.", NOW, 45);
        assertThat(result).isEmpty();
    }

    @Test
    void rejectsAFlightThatLeavesTooSoon() {
        var result = RecoveryRules.check(MISSED, flight("EK203", "DXB", "JFK", 25, "SCHEDULED"), true,
                "COLLECT_AT_AIRPORT", "msg", NOW, 45);
        assertThat(result).hasValueSatisfying(e -> assertThat(e).contains("minimum transfer time"));
    }

    @Test
    void rejectsACancelledFlight() {
        var result = RecoveryRules.check(MISSED, flight("AI101", "DXB", "JFK", 120, "CANCELLED"), true,
                "COLLECT_AT_AIRPORT", "msg", NOW, 45);
        assertThat(result).hasValueSatisfying(e -> assertThat(e).contains("CANCELLED"));
    }

    @Test
    void rejectsTheWrongRoute() {
        var result = RecoveryRules.check(MISSED, flight("EK001", "DXB", "LHR", 120, "SCHEDULED"), true,
                "COLLECT_AT_AIRPORT", "msg", NOW, 45);
        assertThat(result).hasValueSatisfying(e -> assertThat(e).contains("LHR"));
    }

    @Test
    void rejectsCourierWithoutAnAddress() {
        var result = RecoveryRules.check(MISSED, flight("EK205", "DXB", "JFK", 180, "SCHEDULED"), false,
                "COURIER_TO_ADDRESS", "msg", NOW, 45);
        assertThat(result).hasValueSatisfying(e -> assertThat(e).contains("No home address"));
    }
}
