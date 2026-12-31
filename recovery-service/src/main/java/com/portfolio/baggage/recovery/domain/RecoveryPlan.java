package com.portfolio.baggage.recovery.domain;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "recovery_plans")
public class RecoveryPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long caseId;
    private String newFlightNo;
    private String deliveryOption;
    private String passengerMessage;
    private String reasoning;
    private String confidence;

    @Enumerated(EnumType.STRING)
    private PlanStatus status;

    private String decidedBy;
    private OffsetDateTime decidedAt;
    private String decisionNote;
    private OffsetDateTime createdAt;

    @Version
    private long version;

    protected RecoveryPlan() {}

    public RecoveryPlan(Long caseId, String newFlightNo, String deliveryOption, String passengerMessage,
                        String reasoning, String confidence) {
        this.caseId = caseId;
        this.newFlightNo = newFlightNo;
        this.deliveryOption = deliveryOption;
        this.passengerMessage = passengerMessage;
        this.reasoning = reasoning;
        this.confidence = confidence;
        this.status = PlanStatus.PENDING_APPROVAL;
        this.createdAt = OffsetDateTime.now();
    }

    public void approve(String by, String note) {
        decide(PlanStatus.APPROVED, by, note);
    }

    public void reject(String by, String note) {
        decide(PlanStatus.REJECTED, by, note);
    }

    public void supersede() {
        decide(PlanStatus.SUPERSEDED, null, null);
    }

    private void decide(PlanStatus newStatus, String by, String note) {
        if (status != PlanStatus.PENDING_APPROVAL) {
            throw new IllegalStateException("Plan " + id + " is already " + status);
        }
        this.status = newStatus;
        this.decidedBy = by;
        this.decisionNote = note;
        this.decidedAt = OffsetDateTime.now();
    }

    public Long getId() { return id; }
    public Long getCaseId() { return caseId; }
    public String getNewFlightNo() { return newFlightNo; }
    public String getDeliveryOption() { return deliveryOption; }
    public String getPassengerMessage() { return passengerMessage; }
    public String getReasoning() { return reasoning; }
    public String getConfidence() { return confidence; }
    public PlanStatus getStatus() { return status; }
    public String getDecidedBy() { return decidedBy; }
    public OffsetDateTime getDecidedAt() { return decidedAt; }
    public String getDecisionNote() { return decisionNote; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public long getVersion() { return version; }
}
