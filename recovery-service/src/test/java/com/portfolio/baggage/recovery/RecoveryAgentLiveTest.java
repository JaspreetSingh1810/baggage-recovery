package com.portfolio.baggage.recovery;

import static org.assertj.core.api.Assertions.assertThat;

import com.portfolio.baggage.recovery.cases.CaseService;
import com.portfolio.baggage.recovery.domain.PlanRepository;
import com.portfolio.baggage.recovery.events.Messages.BagMisconnectedMessage;
import com.portfolio.baggage.recovery.tracking.TrackingClient;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Runs the real model through Ollama. Excluded from the normal build; run it with
 *   ..\mvnw.cmd -pl recovery-service test -DexcludedGroups= -Dtest=RecoveryAgentLiveTest
 * and Ollama running with qwen3:8b pulled.
 */
@Tag("live")
@SpringBootTest(properties = "spring.kafka.listener.auto-startup=false")
@Testcontainers
class RecoveryAgentLiveTest {

    @Container @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @MockitoBean TrackingClient tracking;

    @Autowired CaseService service;
    @Autowired PlanRepository plans;

    @Test
    void modelPicksTheEarliestValidFlightAndCourier() {
        TestTracking.stub(tracking);
        long caseId = service.open(new BagMisconnectedMessage("0176123456", "EK201", "DXB", OffsetDateTime.now()))
                .orElseThrow();

        service.runAgent(caseId);

        var plan = plans.pendingPlan(caseId).orElseThrow();
        assertThat(plan.getNewFlightNo()).isEqualTo("EK205");      // EK203 too soon, AI101 cancelled
        assertThat(plan.getDeliveryOption()).isEqualTo("COURIER_TO_ADDRESS");
        assertThat(plan.getPassengerMessage()).contains("0176123456");
    }
}
