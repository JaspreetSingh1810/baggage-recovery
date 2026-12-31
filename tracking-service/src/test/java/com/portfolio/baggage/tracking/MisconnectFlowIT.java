package com.portfolio.baggage.tracking;

import static org.assertj.core.api.Assertions.assertThat;

import com.portfolio.baggage.tracking.detection.MisconnectDetector;
import com.portfolio.baggage.tracking.domain.BagRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

@SpringBootTest(properties = "spring.kafka.listener.auto-startup=false")
@Testcontainers
class MisconnectFlowIT {

    @Container @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Container @ServiceConnection
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:3.8.0");

    @Autowired MisconnectDetector detector;
    @Autowired BagRepository bags;

    @Test
    void flagsOnlyTheBagWithoutALoadScanAndOnlyOnce() {
        bags.setFlightStatus("EK201", "DEPARTED");

        List<String> misconnected = detector.checkDepartedFlight("EK201");

        assertThat(misconnected).containsExactly("0176123456");
        assertThat(bags.bag("0176123456").orElseThrow().status()).isEqualTo("MISCONNECTED");
        assertThat(bags.bag("0176987654").orElseThrow().status()).isEqualTo("LOADED");
        assertThat(detector.checkDepartedFlight("EK201")).isEmpty();   // a replayed event changes nothing
    }
}
