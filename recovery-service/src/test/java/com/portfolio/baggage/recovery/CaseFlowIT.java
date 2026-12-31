package com.portfolio.baggage.recovery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.portfolio.baggage.recovery.agent.OllamaClient;
import com.portfolio.baggage.recovery.agent.OllamaClient.ChatResponse;
import com.portfolio.baggage.recovery.agent.OllamaClient.Message;
import com.portfolio.baggage.recovery.agent.OllamaClient.ToolCall;
import com.portfolio.baggage.recovery.cases.CaseService;
import com.portfolio.baggage.recovery.domain.*;
import com.portfolio.baggage.recovery.events.Messages.BagMisconnectedMessage;
import com.portfolio.baggage.recovery.tracking.TrackingClient;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * The whole recovery flow against a real Postgres, with tracking-service and the model stubbed:
 * open case → agent proposes → manager approves → rebook called and email queued.
 */
@SpringBootTest(properties = "spring.kafka.listener.auto-startup=false")
@Testcontainers
class CaseFlowIT {

    @Container @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @MockitoBean TrackingClient tracking;
    @MockitoBean OllamaClient ollama;

    @Autowired CaseService service;
    @Autowired CaseRepository cases;
    @Autowired PlanRepository plans;
    @Autowired NotificationRepository notifications;

    @BeforeEach
    void stubs() {
        TestTracking.stub(tracking);
    }

    static ChatResponse toolCall(String name, Map<String, Object> args) {
        return new ChatResponse(new Message("assistant", "", List.of(new ToolCall(new ToolCall.Function(name, args))), null), 100, 20);
    }

    static ChatResponse answer(String text) {
        return new ChatResponse(new Message("assistant", text, null, null), 100, 20);
    }

    @Test
    void agentProposesThenManagerApproves() {
        // the model first tries a flight that leaves too soon, gets the error back, then fixes it
        when(ollama.chat(anyList(), anyList())).thenReturn(
                toolCall("get_bag_journey", Map.of()),
                toolCall("propose_recovery_plan", plan("EK203")),
                toolCall("propose_recovery_plan", plan("EK205")),
                answer("Bag 0176123456 rebooked on EK205 with courier delivery."));

        long caseId = service.open(new BagMisconnectedMessage("0176123456", "EK201", "DXB", OffsetDateTime.now()))
                .orElseThrow();
        var result = service.runAgent(caseId);

        assertThat(result.status()).isEqualTo("COMPLETED");
        assertThat(cases.findById(caseId).orElseThrow().getStatus()).isEqualTo(CaseStatus.PENDING_APPROVAL);
        RecoveryPlan pending = plans.pendingPlan(caseId).orElseThrow();
        assertThat(pending.getNewFlightNo()).isEqualTo("EK205");

        service.approve(caseId, "duty.manager", "ok");

        verify(tracking).rebook("0176123456", "EK201", "EK205");
        assertThat(cases.findById(caseId).orElseThrow().getStatus()).isEqualTo(CaseStatus.APPROVED);
        assertThat(notifications.findByCaseId(caseId)).singleElement()
                .satisfies(n -> assertThat(n.getPnr()).isEqualTo("PNR7QK"));
    }

    @Test
    void aDuplicateEventDoesNotOpenASecondCase() {
        var event = new BagMisconnectedMessage("0176123456", "EK999", "DXB", OffsetDateTime.now());
        assertThat(service.open(event)).isPresent();
        assertThat(service.open(event)).isEmpty();
    }

    @Test
    void twoConcurrentDecisionsCannotBothWin() {
        long caseId = service.open(new BagMisconnectedMessage("0176123456", "EK777", "DXB", OffsetDateTime.now()))
                .orElseThrow();
        RecoveryPlan saved = plans.save(new RecoveryPlan(caseId, "EK205", "COLLECT_AT_AIRPORT", "msg", "why", "HIGH"));

        RecoveryPlan first = plans.findById(saved.getId()).orElseThrow();    // two managers load the same plan
        RecoveryPlan second = plans.findById(saved.getId()).orElseThrow();
        first.approve("alice", null);
        plans.save(first);
        second.reject("bob", null);

        assertThatThrownBy(() -> plans.save(second)).isInstanceOf(ObjectOptimisticLockingFailureException.class);
    }

    private static Map<String, Object> plan(String flightNo) {
        return Map.of("new_flight_no", flightNo,
                "delivery_option", "COURIER_TO_ADDRESS",
                "passenger_message", "We're sorry: bag 0176123456 missed its flight and is now on " + flightNo
                        + ". We will courier it to your address on file.",
                "reasoning", "Earliest valid flight; GOLD passenger with an address.",
                "confidence", "HIGH");
    }
}
