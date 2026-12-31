package com.portfolio.baggage.tracking.events;

import java.time.OffsetDateTime;

public final class Messages {
    private Messages() {}

    public record ScanMessage(String tagNumber, String scanType, String location,
                              String flightNo, OffsetDateTime scannedAt) {}

    public record FlightEventMessage(String flightNo, String status, OffsetDateTime at) {}

    /** The contract with recovery-service. Add fields; never rename or remove them. */
    public record BagMisconnectedMessage(String tagNumber, String missedFlightNo, String location,
                                         OffsetDateTime detectedAt) {}
}
