package com.portfolio.baggage.recovery.agent;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** One tool the agent can call: its JSON schema plus the Java code that runs it. */
public record AgentTool(String name,
                        String description,
                        Map<String, Object> properties,
                        List<String> required,
                        Function<Map<String, Object>, Object> handler) {

    public Map<String, Object> definition() {
        return Map.of("type", "function", "function", Map.of(
                "name", name,
                "description", description,
                "parameters", Map.of("type", "object", "properties", properties, "required", required)));
    }

    // schema helpers
    public static Map<String, Object> string(String description) {
        return Map.of("type", "string", "description", description);
    }

    public static Map<String, Object> integer(String description) {
        return Map.of("type", "integer", "description", description);
    }

    public static Map<String, Object> oneOf(String description, String... values) {
        return Map.of("type", "string", "enum", List.of(values), "description", description);
    }

    public static Map<String, Object> listOf(String description, Map<String, Object> items) {
        return Map.of("type", "array", "items", items, "description", description);
    }

    public static Map<String, Object> props(Object... keyValues) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            map.put((String) keyValues[i], keyValues[i + 1]);
        }
        return map;
    }

    // input helpers: forgiving about types, clear about what's wrong
    public static String str(Map<String, Object> in, String key) {
        Object v = in.get(key);
        if (v == null) throw new IllegalArgumentException("Missing input '" + key + "'.");
        return v.toString();
    }

    public static int num(Map<String, Object> in, String key) {
        Object v = in.get(key);
        if (v instanceof Number n) return n.intValue();
        if (v instanceof String s && s.strip().matches("-?\\d+")) return Integer.parseInt(s.strip());
        throw new IllegalArgumentException("Input '" + key + "' must be a whole number.");
    }

    @SuppressWarnings("unchecked")
    public static List<Object> list(Map<String, Object> in, String key) {
        Object v = in.get(key);
        if (v instanceof List<?> l) return (List<Object>) l;
        if (v instanceof String s && !s.isBlank()) return List.of(s);
        throw new IllegalArgumentException("Input '" + key + "' must be a list.");
    }
}
