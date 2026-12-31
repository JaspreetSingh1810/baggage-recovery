package com.portfolio.baggage.tracking.domain;

import java.math.BigDecimal;

public record Bag(String tagNumber, String pnr, String finalDestination, String status,
                  String lastLocation, BigDecimal weightKg) {}
