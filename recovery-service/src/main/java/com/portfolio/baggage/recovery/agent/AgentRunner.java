package com.portfolio.baggage.recovery.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.portfolio.baggage.recovery.agent.OllamaClient.ChatResponse;
import com.portfolio.baggage.recovery.agent.OllamaClient.Message;
import com.portfolio.baggage.recovery.agent.OllamaClient.ToolCall;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** The agent loop: ask the model, run the tools it asks for, repeat until it answers. */
@Component
public class AgentRunner {

    private static final Logger log = LoggerFactory.getLogger(AgentRunner.class);
    private static final int MAX_TOOL_OUTPUT_CHARS = 12_000;

    public record Result(long runId, String status, String finalText, long inputTokens, long outputTokens) {}

    private final OllamaClient ollama;
    private final AgentRunLog runLog;
    private final ObjectMapper json;
    private final AgentProperties props;
    private final MeterRegistry metrics;

    public AgentRunner(OllamaClient ollama, AgentRunLog runLog, ObjectMapper json, AgentProperties props,
                       MeterRegistry metrics) {
        this.ollama = ollama;
        this.runLog = runLog;
        this.json = json;
        this.props = props;
        this.metrics = metrics;
    }

    public Result run(String agent, String caseRef, String systemPrompt, String task, List<AgentTool> tools) {
        Map<String, AgentTool> byName = new HashMap<>();
        tools.forEach(t -> byName.put(t.name(), t));
        List<Map<String, Object>> definitions = tools.stream().map(AgentTool::definition).toList();
        long runId = runLog.start(agent, caseRef, props.model());
        Timer.Sample timer = Timer.start(metrics);

        List<Message> messages = new ArrayList<>();
        messages.add(Message.system(systemPrompt));
        messages.add(Message.user(task));

        long in = 0, out = 0;
        String status = "MAX_TURNS";
        String finalText = "";
        try {
            for (int turn = 1; turn <= props.maxTurns(); turn++) {
                ChatResponse response = ollama.chat(messages, definitions);
                in += response.promptTokens();
                out += response.outputTokens();
                Message reply = response.message();
                messages.add(reply);

                List<ToolCall> calls = reply.toolCalls() == null ? List.of() : reply.toolCalls();
                if (calls.isEmpty()) {
                    finalText = reply.content();
                    status = "COMPLETED";
                    break;
                }
                for (ToolCall call : calls) {
                    String output = execute(runId, turn, call.function(), byName);
                    messages.add(Message.toolResult(call.function().name(), output));
                }
            }
        } catch (Exception e) {
            log.error("Agent run {} failed", runId, e);
            status = "ERROR";
            finalText = String.valueOf(e.getMessage());
        }

        runLog.finish(runId, status, finalText, in, out);
        timer.stop(Timer.builder("agent.run").description("Duration of one agent run")
                .tag("agent", agent).tag("status", status).register(metrics));
        log.info("Agent {} run {} for {} finished: {} ({} in / {} out tokens)",
                agent, runId, caseRef, status, in, out);
        return new Result(runId, status, finalText, in, out);
    }

    private String execute(long runId, int turn, ToolCall.Function call, Map<String, AgentTool> byName) {
        long start = System.currentTimeMillis();
        String inputJson = "{}";
        String output;
        boolean error = false;
        try {
            Map<String, Object> input = call.arguments() == null ? Map.of() : call.arguments();
            inputJson = json.writeValueAsString(input);
            AgentTool tool = byName.get(call.name());
            if (tool == null) {
                throw new IllegalArgumentException("Unknown tool " + call.name() + ". Available: " + byName.keySet());
            }
            output = json.writeValueAsString(tool.handler().apply(input));
        } catch (Exception e) {
            output = "Error: " + e.getMessage() + " Fix the input and call the tool again.";
            error = true;
        }
        if (output.length() > MAX_TOOL_OUTPUT_CHARS) {
            output = output.substring(0, MAX_TOOL_OUTPUT_CHARS) + " ...(truncated)";
        }
        runLog.step(runId, turn, call.name(), inputJson, output, error, System.currentTimeMillis() - start);
        return output;
    }
}
