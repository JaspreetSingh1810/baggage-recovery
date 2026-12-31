package com.portfolio.baggage.recovery;

import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class RecoveryApplication {
    public static void main(String[] args) {
        // Servers run in UTC. It also avoids Windows zone names such as "Asia/Calcutta",
        // which PostgreSQL rejects when the JDBC driver sends the JVM time zone.
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        SpringApplication.run(RecoveryApplication.class, args);
    }
}
