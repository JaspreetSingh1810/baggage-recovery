package com.portfolio.baggage.recovery.tracking;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/**
 * tracking-service's view of a bag. It never includes the passenger's address: this service only
 * needs to know whether one exists. Legs and scans stay as maps because they are passed straight to the agent.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record BagJourney(OffsetDateTime nowUtc, BagView bag, PassengerSummary passenger,
                         List<Map<String, Object>> legs, List<Map<String, Object>> scans) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record BagView(String tagNumber, String pnr, String finalDestination, String status,
                          String lastLocation, BigDecimal weightKg) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PassengerSummary(String name, String tier, boolean hasHomeAddress) {}
}
