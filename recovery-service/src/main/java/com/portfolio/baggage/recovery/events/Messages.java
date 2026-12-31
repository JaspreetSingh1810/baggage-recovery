package com.portfolio.baggage.recovery.events;

import java.time.OffsetDateTime;

public final class Messages {
    private Messages() {}

    public static final String BAG_MISCONNECTED = "bag-misconnected";   // created by tracking-service

    /** Same shape as tracking-service's message. Unknown fields are ignored, so tracking can add more. */
    public record BagMisconnectedMessage(String tagNumber, String missedFlightNo, String location,
                                         OffsetDateTime detectedAt) {}
}
