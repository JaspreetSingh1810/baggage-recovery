package com.portfolio.baggage.recovery.agent;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Append-only audit log. Plain SQL: it is write-once data with no entity lifecycle to manage. */
@Component
public class AgentRunLog {

    private final JdbcClient jdbc;

    public AgentRunLog(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public long start(String agent, String caseRef, String model) {
        return jdbc.sql("""
                INSERT INTO agent_runs (agent, case_ref, model, status)
                VALUES (:agent, :caseRef, :model, 'RUNNING') RETURNING id""")
                .param("agent", agent).param("caseRef", caseRef).param("model", model)
                .query(Long.class).single();
    }

    public void step(long runId, int turn, String tool, String input, String output,
                     boolean error, long durationMs) {
        jdbc.sql("""
                INSERT INTO agent_steps (run_id, turn, tool_name, input_json, output_json, is_error, duration_ms)
                VALUES (:runId, :turn, :tool, :input, :output, :error, :ms)""")
                .param("runId", runId).param("turn", turn).param("tool", tool)
                .param("input", input).param("output", output)
                .param("error", error).param("ms", durationMs)
                .update();
    }

    public void finish(long runId, String status, String finalText, long inputTokens, long outputTokens) {
        jdbc.sql("""
                UPDATE agent_runs SET status = :status, final_text = :text, input_tokens = :in,
                       output_tokens = :out, finished_at = now()
                WHERE id = :id""")
                .param("status", status).param("text", finalText)
                .param("in", inputTokens).param("out", outputTokens).param("id", runId)
                .update();
    }

    public List<Long> runIds(String caseRef) {
        return jdbc.sql("SELECT id FROM agent_runs WHERE case_ref = :ref ORDER BY id")
                .param("ref", caseRef).query(Long.class).list();
    }

    public Map<String, Object> details(long runId) {
        Map<String, Object> run = jdbc.sql("SELECT * FROM agent_runs WHERE id = :id")
                .param("id", runId).query().singleRow();
        var steps = jdbc.sql("SELECT * FROM agent_steps WHERE run_id = :id ORDER BY id")
                .param("id", runId).query().listOfRows();
        return Map.of("run", run, "steps", steps);
    }
}
