package com.portfolio.baggage.recovery.events;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.baggage.recovery.cases.CaseService;
import com.portfolio.baggage.recovery.events.Messages.BagMisconnectedMessage;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class RecoveryListener {

    private final ObjectMapper json;
    private final CaseService cases;

    public RecoveryListener(ObjectMapper json, CaseService cases) {
        this.json = json;
        this.cases = cases;
    }

    /** A run can take minutes, so application.yml raises max.poll.interval.ms and polls one record at a time. */
    @KafkaListener(id = "bag-misconnected", topics = Messages.BAG_MISCONNECTED)
    public void onBagMisconnected(String payload) throws Exception {
        BagMisconnectedMessage m = json.readValue(payload, BagMisconnectedMessage.class);
        cases.open(m).ifPresent(cases::runAgent);
    }
}
