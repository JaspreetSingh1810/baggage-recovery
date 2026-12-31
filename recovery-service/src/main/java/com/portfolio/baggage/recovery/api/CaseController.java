package com.portfolio.baggage.recovery.api;

import com.portfolio.baggage.recovery.agent.AgentRunLog;
import com.portfolio.baggage.recovery.agent.AgentRunner;
import com.portfolio.baggage.recovery.cases.CaseService;
import com.portfolio.baggage.recovery.domain.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/cases")
public class CaseController {

    public record Decision(@NotBlank String by, String note) {}

    private final CaseRepository cases;
    private final PlanRepository plans;
    private final NotificationRepository notifications;
    private final AgentRunLog runLog;
    private final CaseService service;

    public CaseController(CaseRepository cases, PlanRepository plans, NotificationRepository notifications,
                          AgentRunLog runLog, CaseService service) {
        this.cases = cases;
        this.plans = plans;
        this.notifications = notifications;
        this.runLog = runLog;
        this.service = service;
    }

    @GetMapping
    public List<MishandledCase> all() {
        return cases.findAllByOrderByIdDesc();
    }

    @GetMapping("/{id}")
    public Map<String, Object> get(@PathVariable long id) {
        MishandledCase c = cases.findById(id).orElseThrow(() -> new NoSuchElementException("No case " + id));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("case", c);
        out.put("plans", plans.findByCaseIdOrderByIdDesc(id));
        out.put("notifications", notifications.findByCaseId(id));
        out.put("agentRunIds", runLog.runIds("case-" + id));
        return out;
    }

    @PostMapping("/{id}/approve")
    public RecoveryPlan approve(@PathVariable long id, @Valid @RequestBody Decision d) {
        return service.approve(id, d.by(), d.note());
    }

    @PostMapping("/{id}/reject")
    public RecoveryPlan reject(@PathVariable long id, @Valid @RequestBody Decision d) {
        return service.reject(id, d.by(), d.note());
    }

    @PostMapping("/{id}/rerun")
    public AgentRunner.Result rerun(@PathVariable long id) {
        return service.rerun(id);
    }
}
