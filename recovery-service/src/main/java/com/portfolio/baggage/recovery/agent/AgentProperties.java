package com.portfolio.baggage.recovery.agent;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("agent")
public record AgentProperties(String baseUrl, String model, int maxTurns,
                              int contextTokens, Boolean think, Duration timeout) {}
