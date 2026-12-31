package com.portfolio.baggage.recovery;

import static org.assertj.core.api.Assertions.assertThat;

import com.portfolio.baggage.recovery.agent.OllamaRetryPredicate;
import java.net.ConnectException;
import java.net.SocketTimeoutException;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;

class OllamaRetryPredicateTest {

    final OllamaRetryPredicate retry = new OllamaRetryPredicate();

    @Test
    void retriesWhenOllamaIsNotReachable() {
        assertThat(retry.test(new ResourceAccessException("I/O error", new ConnectException("refused")))).isTrue();
    }

    @Test
    void doesNotRetryASlowReply() {
        assertThat(retry.test(new ResourceAccessException("I/O error", new SocketTimeoutException("Read timed out"))))
                .isFalse();
    }
}
