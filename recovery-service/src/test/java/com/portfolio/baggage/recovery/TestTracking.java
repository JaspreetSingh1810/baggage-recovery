package com.portfolio.baggage.recovery;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.portfolio.baggage.recovery.tracking.BagJourney;
import com.portfolio.baggage.recovery.tracking.FlightView;
import com.portfolio.baggage.recovery.tracking.TrackingClient;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Stubs tracking-service with the demo scenario, so recovery-service can be tested on its own. */
final class TestTracking {

    private TestTracking() {}

    static void stub(TrackingClient tracking) {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        FlightView ek201 = new FlightView("EK201", "DXB", "JFK", now.minusMinutes(20), now.plusHours(13), "DEPARTED");
        FlightView ek203 = new FlightView("EK203", "DXB", "JFK", now.plusMinutes(25), now.plusHours(14), "SCHEDULED");
        FlightView ai101 = new FlightView("AI101", "DXB", "JFK", now.plusHours(2), now.plusHours(16), "CANCELLED");
        FlightView ek205 = new FlightView("EK205", "DXB", "JFK", now.plusHours(3), now.plusHours(17), "SCHEDULED");
        Map<String, FlightView> flights = Map.of("EK201", ek201, "EK203", ek203, "AI101", ai101, "EK205", ek205);

        when(tracking.flight(anyString())).thenAnswer(i -> Optional.ofNullable(flights.get(i.getArgument(0, String.class))));
        when(tracking.upcomingFlights("DXB", "JFK")).thenReturn(List.of(ek203, ai101, ek205));
        when(tracking.journey("0176123456")).thenReturn(new BagJourney(now,
                new BagJourney.BagView("0176123456", "PNR7QK", "JFK", "MISCONNECTED", "DXB", new BigDecimal("23.0")),
                new BagJourney.PassengerSummary("Aarav Mehta", "GOLD", true),
                List.of(Map.of("legOrder", 1, "flightNo", "EK511"), Map.of("legOrder", 2, "flightNo", "EK201")),
                List.of(Map.of("scanType", "SORTED", "location", "DXB"))));
    }
}
