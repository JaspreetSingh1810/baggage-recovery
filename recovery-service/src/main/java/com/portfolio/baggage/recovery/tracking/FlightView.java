package com.portfolio.baggage.recovery.tracking;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.OffsetDateTime;

/** A flight as tracking-service returns it. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record FlightView(String flightNo, String origin, String destination,
                         OffsetDateTime scheduledDeparture, OffsetDateTime scheduledArrival, String status) {}
