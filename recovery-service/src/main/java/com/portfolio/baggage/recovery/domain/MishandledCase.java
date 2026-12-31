package com.portfolio.baggage.recovery.domain;

import jakarta.persistence.*;
import java.time.OffsetDateTime;

@Entity
@Table(name = "mishandled_cases")
public class MishandledCase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String tagNumber;
    private String missedFlightNo;
    private String location;

    @Enumerated(EnumType.STRING)
    private CaseStatus status;

    private OffsetDateTime detectedAt;

    /** Optimistic locking: two people changing the same case at once can't both win. */
    @Version
    private long version;

    protected MishandledCase() {}   // for JPA

    public MishandledCase(String tagNumber, String missedFlightNo, String location, OffsetDateTime detectedAt) {
        this.tagNumber = tagNumber;
        this.missedFlightNo = missedFlightNo;
        this.location = location;
        this.detectedAt = detectedAt;
        this.status = CaseStatus.OPEN;
    }

    public void setStatus(CaseStatus status) {
        this.status = status;
    }

    public Long getId() { return id; }
    public String getTagNumber() { return tagNumber; }
    public String getMissedFlightNo() { return missedFlightNo; }
    public String getLocation() { return location; }
    public CaseStatus getStatus() { return status; }
    public OffsetDateTime getDetectedAt() { return detectedAt; }
    public long getVersion() { return version; }
}
