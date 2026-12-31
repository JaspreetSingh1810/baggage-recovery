package com.portfolio.baggage.tracking.api;

import com.portfolio.baggage.tracking.domain.BagRepository;
import com.portfolio.baggage.tracking.events.EventPublisher;
import com.portfolio.baggage.tracking.events.Messages.FlightEventMessage;
import com.portfolio.baggage.tracking.events.Messages.ScanMessage;
import com.portfolio.baggage.tracking.events.Topics;
import java.time.OffsetDateTime;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

/** Stands in for airport scanners and the flight operations system. */
@RestController
@RequestMapping("/simulate")
public class SimulatorController {

    private final BagRepository bags;
    private final EventPublisher publisher;

    public SimulatorController(BagRepository bags, EventPublisher publisher) {
        this.bags = bags;
        this.publisher = publisher;
    }

    @PostMapping("/scans")
    public Map<String, String> scan(@RequestBody ScanMessage scan) {
        publisher.publish(Topics.BAG_SCANS, scan.tagNumber(), scan);
        return Map.of("published", scan.tagNumber());
    }

    @PostMapping("/flights/{flightNo}/depart")
    public Map<String, String> depart(@PathVariable String flightNo) {
        bags.setFlightStatus(flightNo, "DEPARTED");
        publisher.publish(Topics.FLIGHT_EVENTS, flightNo,
                new FlightEventMessage(flightNo, "DEPARTED", OffsetDateTime.now()));
        return Map.of("flightNo", flightNo, "status", "DEPARTED");
    }
}
