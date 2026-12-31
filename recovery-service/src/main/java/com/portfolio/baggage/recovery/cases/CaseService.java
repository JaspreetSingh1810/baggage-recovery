package com.portfolio.baggage.recovery.cases;

import com.portfolio.baggage.recovery.agent.AgentRunner;
import com.portfolio.baggage.recovery.domain.*;
import com.portfolio.baggage.recovery.events.Messages.BagMisconnectedMessage;
import com.portfolio.baggage.recovery.tracking.TrackingClient;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CaseService {

    private static final Logger log = LoggerFactory.getLogger(CaseService.class);

    private final CaseRepository cases;
    private final PlanRepository plans;
    private final NotificationRepository notifications;
    private final TrackingClient tracking;
    private final RecoveryAgent agent;
    private final AgentRunner runner;
    private final MeterRegistry metrics;

    public CaseService(CaseRepository cases, PlanRepository plans, NotificationRepository notifications,
                       TrackingClient tracking, RecoveryAgent agent, AgentRunner runner, MeterRegistry metrics) {
        this.cases = cases;
        this.plans = plans;
        this.notifications = notifications;
        this.tracking = tracking;
        this.agent = agent;
        this.runner = runner;
        this.metrics = metrics;
    }

    /** Opens a case once per bag and flight. Kafka can deliver an event twice, so this must be idempotent. */
    public Optional<Long> open(BagMisconnectedMessage m) {
        if (cases.existsByTagNumberAndMissedFlightNo(m.tagNumber(), m.missedFlightNo())) {
            return Optional.empty();
        }
        try {
            MishandledCase c = cases.save(new MishandledCase(m.tagNumber(), m.missedFlightNo(), m.location(),
                    m.detectedAt()));
            metrics.counter("recovery.cases.opened").increment();
            log.info("Opened case {} for bag {} (missed {})", c.getId(), m.tagNumber(), m.missedFlightNo());
            return Optional.of(c.getId());
        } catch (DataIntegrityViolationException duplicate) {
            return Optional.empty();   // another consumer opened it at the same moment: the unique key won
        }
    }

    /** Not transactional: the run takes minutes, and each step saves its own data. */
    public AgentRunner.Result runAgent(long caseId) {
        MishandledCase c = setStatus(caseId, CaseStatus.AGENT_RUNNING);
        String task = "Case %d: bag %s missed flight %s at %s. Propose a recovery plan."
                .formatted(caseId, c.getTagNumber(), c.getMissedFlightNo(), c.getLocation());
        AgentRunner.Result result = runner.run("baggage-recovery", "case-" + caseId,
                agent.systemPrompt(), task, agent.tools(c));
        boolean proposed = plans.pendingPlan(caseId).isPresent();
        setStatus(caseId, proposed ? CaseStatus.PENDING_APPROVAL : CaseStatus.AGENT_FAILED);
        metrics.counter("recovery.agent.outcome", "outcome", proposed ? "proposed" : "failed").increment();
        return result;
    }

    public AgentRunner.Result rerun(long caseId) {
        find(caseId);
        plans.findByCaseIdAndStatus(caseId, PlanStatus.PENDING_APPROVAL).forEach(p -> {
            p.supersede();
            plans.save(p);
        });
        return runAgent(caseId);
    }

    /**
     * The only code that changes anything outside this service. The rebook call is idempotent, so if
     * this transaction fails after it succeeded, approving again is safe. Two managers approving at
     * the same time: the @Version check makes the second commit fail with a conflict.
     */
    @Transactional
    public RecoveryPlan approve(long caseId, String by, String note) {
        MishandledCase c = find(caseId);
        RecoveryPlan plan = pending(caseId);
        String pnr = tracking.journey(c.getTagNumber()).bag().pnr();

        tracking.rebook(c.getTagNumber(), c.getMissedFlightNo(), plan.getNewFlightNo());
        plan.approve(by, note);
        c.setStatus(CaseStatus.APPROVED);
        notifications.save(new Notification(caseId, pnr, "EMAIL", plan.getPassengerMessage()));
        metrics.counter("recovery.plans.decided", "decision", "approved").increment();
        return plan;
    }

    @Transactional
    public RecoveryPlan reject(long caseId, String by, String note) {
        MishandledCase c = find(caseId);
        RecoveryPlan plan = pending(caseId);
        plan.reject(by, note);
        c.setStatus(CaseStatus.REJECTED);
        metrics.counter("recovery.plans.decided", "decision", "rejected").increment();
        return plan;
    }

    private MishandledCase setStatus(long caseId, CaseStatus status) {
        MishandledCase c = find(caseId);
        c.setStatus(status);
        return cases.save(c);
    }

    private RecoveryPlan pending(long caseId) {
        return plans.pendingPlan(caseId)
                .orElseThrow(() -> new IllegalStateException("No plan is waiting for approval."));
    }

    private MishandledCase find(long caseId) {
        return cases.findById(caseId).orElseThrow(() -> new NoSuchElementException("No case " + caseId));
    }
}
