package com.portfolio.baggage.tracking;

import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class TrackingApplication {
    public static void main(String[] args) {
        // Servers run in UTC. It also avoids Windows zone names such as "Asia/Calcutta",
        // which PostgreSQL rejects when the JDBC driver sends the JVM time zone.
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        SpringApplication.run(TrackingApplication.class, args);
    }
}
