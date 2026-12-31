package com.portfolio.baggage.tracking.domain;

import java.time.OffsetDateTime;

public record ScanEvent(String scanType, String location, String flightNo, OffsetDateTime scannedAt) {}
