package com.portfolio.baggage.tracking.domain;

import java.time.OffsetDateTime;

public record Flight(String flightNo, String origin, String destination,
                     OffsetDateTime scheduledDeparture, OffsetDateTime scheduledArrival, String status) {}
