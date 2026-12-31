package com.portfolio.baggage.tracking.events;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** This service owns these topics, so it creates them. bag-misconnected is read by recovery-service. */
@Configuration
public class Topics {
    public static final String BAG_SCANS = "bag-scans";
    public static final String FLIGHT_EVENTS = "flight-events";
    public static final String BAG_MISCONNECTED = "bag-misconnected";

    @Bean NewTopic bagScans()        { return TopicBuilder.name(BAG_SCANS).partitions(3).replicas(1).build(); }
    @Bean NewTopic flightEvents()    { return TopicBuilder.name(FLIGHT_EVENTS).partitions(1).replicas(1).build(); }
    @Bean NewTopic bagMisconnected() { return TopicBuilder.name(BAG_MISCONNECTED).partitions(3).replicas(1).build(); }
}
