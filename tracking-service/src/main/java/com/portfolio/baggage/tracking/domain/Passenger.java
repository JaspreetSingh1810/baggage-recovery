package com.portfolio.baggage.tracking.domain;

public record Passenger(String pnr, String fullName, String email, String tier, String homeAddress) {

    public boolean hasHomeAddress() {
        return homeAddress != null && !homeAddress.isBlank();
    }
}
