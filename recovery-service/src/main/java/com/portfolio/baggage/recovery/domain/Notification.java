package com.portfolio.baggage.recovery.domain;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

/** Outbox row: a separate sender would email it. Nothing in this service sends messages itself. */
@Entity
@Table(name = "notifications")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long caseId;
    private String pnr;
    private String channel;
    private String body;
    private OffsetDateTime createdAt;

    protected Notification() {}

    public Notification(Long caseId, String pnr, String channel, String body) {
        this.caseId = caseId;
        this.pnr = pnr;
        this.channel = channel;
        this.body = body;
        this.createdAt = OffsetDateTime.now();
    }

    public Long getId() { return id; }
    public Long getCaseId() { return caseId; }
    public String getPnr() { return pnr; }
    public String getChannel() { return channel; }
    public String getBody() { return body; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
