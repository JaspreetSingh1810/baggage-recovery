package com.portfolio.baggage.recovery.agent;

import java.net.ConnectException;
import java.util.function.Predicate;

/**
 * Retry a model call only if the connection failed. A read timeout means the model was working
 * for minutes already; retrying it would just double the wait.
 */
public class OllamaRetryPredicate implements Predicate<Throwable> {

    @Override
    public boolean test(Throwable t) {
        for (Throwable c = t; c != null; c = c.getCause()) {
            if (c instanceof ConnectException) return true;
        }
        return false;
    }
}
