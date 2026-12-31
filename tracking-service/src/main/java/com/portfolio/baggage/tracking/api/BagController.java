package com.portfolio.baggage.tracking.api;

import com.portfolio.baggage.tracking.domain.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.NoSuchElementException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/bags")
public class BagController {

    public record RebookRequest(@NotBlank String fromFlight, @NotBlank String toFlight) {}

    private final BagRepository bags;

    public BagController(BagRepository bags) {
        this.bags = bags;
    }

    @GetMapping("/{tag}")
    public BagJourney journey(@PathVariable String tag) {
        Bag bag = bags.bag(tag).orElseThrow(() -> new NoSuchElementException("No bag " + tag));
        Passenger p = bags.passenger(bag.pnr()).orElseThrow();
        return new BagJourney(OffsetDateTime.now(ZoneOffset.UTC), bag,
                new BagJourney.PassengerSummary(p.fullName(), p.tier(), p.hasHomeAddress()),
                bags.legs(tag), bags.scans(tag));
    }

    /**
     * Called by recovery-service after a duty manager approves a plan. Idempotent: calling it again
     * after a success returns the same answer, so the caller can retry safely.
     */
    @PostMapping("/{tag}/rebook")
    @Transactional
    public Map<String, String> rebook(@PathVariable String tag, @Valid @RequestBody RebookRequest r) {
        Bag bag = bags.bag(tag).orElseThrow(() -> new NoSuchElementException("No bag " + tag));
        Flight to = bags.flight(r.toFlight())
                .orElseThrow(() -> new NoSuchElementException("No flight " + r.toFlight()));
        if (!"SCHEDULED".equals(to.status())) {
            throw new IllegalStateException("Flight " + to.flightNo() + " is " + to.status());
        }
        boolean alreadyDone = "REROUTED".equals(bag.status()) && bags.hasLegOn(tag, r.toFlight());
        if (!alreadyDone) {
            if (!bags.moveLeg(tag, r.fromFlight(), r.toFlight())) {
                throw new IllegalStateException("Bag " + tag + " has no leg on " + r.fromFlight());
            }
            bags.updateBag(tag, "REROUTED", bag.lastLocation());
        }
        return Map.of("tagNumber", tag, "flightNo", r.toFlight(), "status", "REROUTED");
    }
}
