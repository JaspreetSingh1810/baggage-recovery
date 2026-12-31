package com.portfolio.baggage.recovery.agent;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** A thin wrapper over Ollama's POST /api/chat. The records match the JSON Ollama sends and expects. */
@Component
public class OllamaClient {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ToolCall(Function function) {
        @JsonIgnoreProperties(ignoreUnknown = true)
        public record Function(String name, Map<String, Object> arguments) {}
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Message(String role, String content,
                          @JsonProperty("tool_calls") List<ToolCall> toolCalls,
                          @JsonProperty("tool_name") String toolName) {

        public static Message system(String text) { return new Message("system", text, null, null); }
        public static Message user(String text) { return new Message("user", text, null, null); }
        public static Message toolResult(String tool, String output) { return new Message("tool", output, null, tool); }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ChatResponse(Message message,
                               @JsonProperty("prompt_eval_count") long promptTokens,
                               @JsonProperty("eval_count") long outputTokens) {}

    private final RestClient http;
    private final AgentProperties props;

    /** The injected builder carries Spring's observation setup, so calls show up in traces and metrics. */
    public OllamaClient(AgentProperties props, RestClient.Builder builder) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(props.timeout());   // a CPU can take minutes for one reply
        this.http = builder.baseUrl(props.baseUrl()).requestFactory(factory).build();
        this.props = props;
    }

    /**
     * Retries only when Ollama could not be reached (see OllamaRetryPredicate), never after a slow
     * reply. The circuit breaker stops hammering Ollama when it is down and fails fast instead.
     */
    @Retry(name = "ollama")
    @CircuitBreaker(name = "ollama")
    public ChatResponse chat(List<Message> messages, List<Map<String, Object>> tools) {
        Map<String, Object> body = new HashMap<>();
        body.put("model", props.model());
        body.put("messages", messages);
        body.put("tools", tools);
        body.put("stream", false);
        body.put("options", Map.of("temperature", 0, "num_ctx", props.contextTokens()));
        if (props.think() != null) {
            body.put("think", props.think());
        }
        return http.post().uri("/api/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(ChatResponse.class);
    }
}
