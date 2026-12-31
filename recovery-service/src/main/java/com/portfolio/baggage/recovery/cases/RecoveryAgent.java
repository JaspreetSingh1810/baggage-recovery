package com.portfolio.baggage.recovery.cases;

import static com.portfolio.baggage.recovery.agent.AgentTool.*;

import com.portfolio.baggage.recovery.agent.AgentTool;
import com.portfolio.baggage.recovery.domain.MishandledCase;
import com.portfolio.baggage.recovery.domain.PlanRepository;
import com.portfolio.baggage.recovery.domain.RecoveryPlan;
import com.portfolio.baggage.recovery.tracking.BagJourney;
import com.portfolio.baggage.recovery.tracking.FlightView;
import com.portfolio.baggage.recovery.tracking.TrackingClient;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class RecoveryAgent {

    private static final String SYSTEM_PROMPT = """
            You are a baggage recovery agent at an airline hub. A checked bag has missed its
            connecting flight. Propose ONE recovery plan; a human duty manager reviews it before
            anything happens.

            How to work:
            1. Call get_bag_journey to see the bag, its flight legs, its scans and the passenger.
            2. Call find_next_flights for the origin and destination of the missed flight.
            3. Choose the earliest flight that is SCHEDULED and leaves at least %d minutes from now.
            4. Choose delivery: COURIER_TO_ADDRESS for GOLD passengers with a home address on file
               (hasHomeAddress is true), otherwise COLLECT_AT_AIRPORT.
            5. Write passenger_message in under 80 words: apologise once, name the new flight, say how
               the bag will reach them, and include the bag tag number. Do not promise compensation or
               an exact delivery time.
            6. Call propose_recovery_plan once. If it returns an error, fix the problem and call it again.

            Rules:
            - Use only facts returned by the tools. Never invent flights, times or addresses.
            - You cannot rebook bags or message passengers yourself.
            - When the plan is saved, reply with one sentence that summarises it.
            """;

    private final TrackingClient tracking;
    private final PlanRepository plans;
    private final int minConnectionMinutes;

    public RecoveryAgent(TrackingClient tracking, PlanRepository plans,
                         @Value("${recovery.min-connection-minutes}") int minConnectionMinutes) {
        this.tracking = tracking;
        this.plans = plans;
        this.minConnectionMinutes = minConnectionMinutes;
    }

    public String systemPrompt() {
        return SYSTEM_PROMPT.formatted(minConnectionMinutes);
    }

    /** Tools are built per case: the case id is fixed here and never comes from the model. */
    public List<AgentTool> tools(MishandledCase c) {
        return List.of(
            new AgentTool("get_bag_journey",
                "Get the bag for this case: status, current location, flight legs in order, all scans, "
                    + "the passenger's tier and whether a home address is on file, and the current time (UTC).",
                props(), List.of(),
                in -> tracking.journey(c.getTagNumber())),

            new AgentTool("find_next_flights",
                "List flights on a route that have not departed yet, earliest first, including cancelled "
                    + "ones. Each has minutes_until_departure and status.",
                props("origin", string("IATA airport code, e.g. DXB"),
                      "destination", string("IATA airport code, e.g. JFK")),
                List.of("origin", "destination"),
                in -> nextFlights(str(in, "origin"), str(in, "destination"))),

            new AgentTool("propose_recovery_plan",
                "Save your recovery plan for human approval. Returns the plan id, or an error to fix.",
                props("new_flight_no", string("Flight that should carry the bag, e.g. EK205"),
                      "delivery_option", oneOf("How the bag reaches the passenger",
                              "COLLECT_AT_AIRPORT", "COURIER_TO_ADDRESS"),
                      "passenger_message", string("Message to the passenger, under 80 words"),
                      "reasoning", string("Why this flight and delivery option, for the duty manager"),
                      "confidence", oneOf("Your confidence in the plan", "HIGH", "MEDIUM", "LOW")),
                List.of("new_flight_no", "delivery_option", "passenger_message", "reasoning", "confidence"),
                in -> propose(c, in)));
    }

    private List<Map<String, Object>> nextFlights(String origin, String destination) {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        return tracking.upcomingFlights(origin, destination).stream()
                .map(f -> Map.<String, Object>of(
                        "flight_no", f.flightNo(),
                        "departure_utc", f.scheduledDeparture(),
                        "minutes_until_departure", Duration.between(now, f.scheduledDeparture()).toMinutes(),
                        "status", f.status()))
                .toList();
    }

    private Map<String, Object> propose(MishandledCase c, Map<String, Object> in) {
        if (plans.pendingPlan(c.getId()).isPresent()) {
            throw new IllegalStateException("A plan is already waiting for approval for this case.");
        }
        String flightNo = str(in, "new_flight_no").trim().toUpperCase();
        FlightView missed = tracking.flight(c.getMissedFlightNo()).orElseThrow();
        FlightView candidate = tracking.flight(flightNo)
                .orElseThrow(() -> new IllegalArgumentException("Unknown flight " + flightNo));
        BagJourney journey = tracking.journey(c.getTagNumber());

        RecoveryRules.check(missed, candidate, journey.passenger().hasHomeAddress(), str(in, "delivery_option"),
                        str(in, "passenger_message"), OffsetDateTime.now(ZoneOffset.UTC), minConnectionMinutes)
                .ifPresent(error -> { throw new IllegalArgumentException(error); });

        RecoveryPlan plan = plans.save(new RecoveryPlan(c.getId(), flightNo, str(in, "delivery_option"),
                str(in, "passenger_message"), str(in, "reasoning"), str(in, "confidence")));
        return Map.of("plan_id", plan.getId(), "status", "PENDING_APPROVAL");
    }
}
