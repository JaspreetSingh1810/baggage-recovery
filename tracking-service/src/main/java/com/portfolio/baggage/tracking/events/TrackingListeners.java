package com.portfolio.baggage.tracking.events;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.baggage.tracking.detection.MisconnectDetector;
import com.portfolio.baggage.tracking.domain.BagRepository;
import com.portfolio.baggage.tracking.events.Messages.FlightEventMessage;
import com.portfolio.baggage.tracking.events.Messages.ScanMessage;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class TrackingListeners {

    private final ObjectMapper json;
    private final BagRepository bags;
    private final MisconnectDetector detector;

    public TrackingListeners(ObjectMapper json, BagRepository bags, MisconnectDetector detector) {
        this.json = json;
        this.bags = bags;
        this.detector = detector;
    }

    @KafkaListener(id = "bag-scans", topics = Topics.BAG_SCANS)
    public void onScan(String payload) throws Exception {
        ScanMessage m = json.readValue(payload, ScanMessage.class);
        bags.addScan(m.tagNumber(), m.scanType(), m.location(), m.flightNo(), m.scannedAt());
        String status = switch (m.scanType()) {
            case "LOADED" -> "LOADED";
            case "ARRIVED", "SORTED" -> "IN_TRANSIT";
            default -> "CHECKED_IN";
        };
        bags.updateBag(m.tagNumber(), status, m.location());
    }

    @KafkaListener(id = "flight-events", topics = Topics.FLIGHT_EVENTS)
    public void onFlightEvent(String payload) throws Exception {
        FlightEventMessage m = json.readValue(payload, FlightEventMessage.class);
        if ("DEPARTED".equals(m.status())) {
            detector.checkDepartedFlight(m.flightNo());
        }
    }
}
