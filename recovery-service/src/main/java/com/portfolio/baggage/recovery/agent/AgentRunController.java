package com.portfolio.baggage.recovery.agent;

import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/agent-runs")
public class AgentRunController {

    private final AgentRunLog runLog;

    public AgentRunController(AgentRunLog runLog) {
        this.runLog = runLog;
    }

    /** Every tool call the agent made, in order: the audit trail. */
    @GetMapping("/{id}")
    public Map<String, Object> get(@PathVariable long id) {
        return runLog.details(id);
    }
}
