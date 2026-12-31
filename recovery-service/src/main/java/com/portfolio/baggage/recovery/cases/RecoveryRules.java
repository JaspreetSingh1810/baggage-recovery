package com.portfolio.baggage.recovery.cases;

import com.portfolio.baggage.recovery.tracking.FlightView;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.Set;

/** Hard rules a recovery plan must pass. Returns an error message, or empty if the plan is valid. */
public final class RecoveryRules {

    public static final Set<String> DELIVERY_OPTIONS = Set.of("COLLECT_AT_AIRPORT", "COURIER_TO_ADDRESS");

    private RecoveryRules() {}

    public static Optional<String> check(FlightView missed, FlightView candidate, boolean hasHomeAddress,
                                         String delivery, String message,
                                         OffsetDateTime now, int minConnectionMinutes) {
        if (!candidate.origin().equals(missed.origin())) {
            return Optional.of("Flight %s leaves from %s, but the bag is at %s."
                    .formatted(candidate.flightNo(), candidate.origin(), missed.origin()));
        }
        if (!candidate.destination().equals(missed.destination())) {
            return Optional.of("Flight %s goes to %s, but the bag must reach %s."
                    .formatted(candidate.flightNo(), candidate.destination(), missed.destination()));
        }
        if (!"SCHEDULED".equals(candidate.status())) {
            return Optional.of("Flight %s is %s. Choose a SCHEDULED flight."
                    .formatted(candidate.flightNo(), candidate.status()));
        }
        long minutes = Duration.between(now, candidate.scheduledDeparture()).toMinutes();
        if (minutes < minConnectionMinutes) {
            return Optional.of("Flight %s leaves in %d minutes; the minimum transfer time is %d minutes."
                    .formatted(candidate.flightNo(), minutes, minConnectionMinutes));
        }
        if (!DELIVERY_OPTIONS.contains(delivery)) {
            return Optional.of("delivery_option must be one of " + DELIVERY_OPTIONS);
        }
        if ("COURIER_TO_ADDRESS".equals(delivery) && !hasHomeAddress) {
            return Optional.of("No home address on file for this passenger; use COLLECT_AT_AIRPORT.");
        }
        if (message == null || message.isBlank() || message.length() > 600) {
            return Optional.of("passenger_message must be between 1 and 600 characters.");
        }
        return Optional.empty();
    }
}
