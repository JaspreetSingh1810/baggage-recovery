package com.portfolio.baggage.tracking.api;

import com.portfolio.baggage.tracking.domain.BagRepository;
import com.portfolio.baggage.tracking.domain.Flight;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/flights")
public class FlightController {

    private final BagRepository bags;

    public FlightController(BagRepository bags) {
        this.bags = bags;
    }

    @GetMapping("/{flightNo}")
    public Flight flight(@PathVariable String flightNo) {
        return bags.flight(flightNo).orElseThrow(() -> new NoSuchElementException("No flight " + flightNo));
    }

    /** Flights on a route that have not departed yet, earliest first. */
    @GetMapping
    public List<Flight> upcoming(@RequestParam String origin, @RequestParam String destination) {
        return bags.upcomingFlights(origin.toUpperCase(), destination.toUpperCase());
    }
}
