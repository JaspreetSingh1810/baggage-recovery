package com.portfolio.baggage.tracking.domain;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * What other services (and the recovery agent) may see about a bag. The passenger's address and
 * email stay in this service: callers only learn whether an address exists.
 */
public record BagJourney(OffsetDateTime nowUtc, Bag bag, PassengerSummary passenger,
                         List<LegView> legs, List<ScanEvent> scans) {

    public record PassengerSummary(String name, String tier, boolean hasHomeAddress) {}
}
