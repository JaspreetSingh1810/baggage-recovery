package com.portfolio.baggage.tracking.detection;

import com.portfolio.baggage.tracking.domain.BagRepository;
import com.portfolio.baggage.tracking.domain.Flight;
import com.portfolio.baggage.tracking.events.EventPublisher;
import com.portfolio.baggage.tracking.events.Messages.BagMisconnectedMessage;
import com.portfolio.baggage.tracking.events.Topics;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class MisconnectDetector {

    private static final Logger log = LoggerFactory.getLogger(MisconnectDetector.class);

    private final BagRepository bags;
    private final EventPublisher publisher;
    private final Counter misconnects;

    public MisconnectDetector(BagRepository bags, EventPublisher publisher, MeterRegistry metrics) {
        this.bags = bags;
        this.publisher = publisher;
        this.misconnects = Counter.builder("tracking.misconnects")
                .description("Bags detected as missing their connection").register(metrics);
    }

    /** Called when a flight departs: every booked bag without a LOADED scan has misconnected. */
    public List<String> checkDepartedFlight(String flightNo) {
        Flight flight = bags.flight(flightNo).orElseThrow();
        if (!"DEPARTED".equals(flight.status())) return List.of();

        List<String> misconnected = new ArrayList<>();
        for (String tag : bags.bagsWithoutLoadScan(flightNo)) {
            if (bags.markMisconnected(tag, flight.origin())) {
                publisher.publish(Topics.BAG_MISCONNECTED, tag,
                        new BagMisconnectedMessage(tag, flightNo, flight.origin(), OffsetDateTime.now()));
                misconnects.increment();
                log.info("Bag {} missed {} at {}", tag, flightNo, flight.origin());
                misconnected.add(tag);
            }
        }
        return misconnected;
    }
}
