package com.portfolio.baggage.tracking.domain;

import java.time.OffsetDateTime;

public record LegView(int legOrder, String flightNo, String origin, String destination,
                      OffsetDateTime scheduledDeparture, String status) {}
