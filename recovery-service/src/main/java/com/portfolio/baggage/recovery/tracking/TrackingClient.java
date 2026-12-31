package com.portfolio.baggage.recovery.tracking;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * Calls tracking-service. Every call is safe to retry: the reads change nothing, and rebook is
 * idempotent on the tracking side. 4xx answers are not retried and don't open the circuit
 * (see application.yml), because they mean the request was wrong, not that the service is down.
 */
@Component
public class TrackingClient {

    private final RestClient http;

    public TrackingClient(RestClient.Builder builder, @Value("${tracking.base-url}") String baseUrl) {
        this.http = builder.baseUrl(baseUrl).build();
    }

    @Retry(name = "tracking")
    @CircuitBreaker(name = "tracking")
    public BagJourney journey(String tag) {
        return http.get().uri("/bags/{tag}", tag).retrieve().body(BagJourney.class);
    }

    @Retry(name = "tracking")
    @CircuitBreaker(name = "tracking")
    public Optional<FlightView> flight(String flightNo) {
        try {
            return Optional.ofNullable(http.get().uri("/flights/{no}", flightNo).retrieve().body(FlightView.class));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        }
    }

    @Retry(name = "tracking")
    @CircuitBreaker(name = "tracking")
    public List<FlightView> upcomingFlights(String origin, String destination) {
        return http.get()
                .uri(b -> b.path("/flights").queryParam("origin", origin).queryParam("destination", destination).build())
                .retrieve()
                .body(new ParameterizedTypeReference<List<FlightView>>() {});
    }

    @Retry(name = "tracking")
    @CircuitBreaker(name = "tracking")
    public void rebook(String tag, String fromFlight, String toFlight) {
        http.post().uri("/bags/{tag}/rebook", tag)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("fromFlight", fromFlight, "toFlight", toFlight))
                .retrieve()
                .toBodilessEntity();
    }
}
