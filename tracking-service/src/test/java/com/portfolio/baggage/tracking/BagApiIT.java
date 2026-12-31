package com.portfolio.baggage.tracking;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.kafka.KafkaContainer;

@SpringBootTest(properties = "spring.kafka.listener.auto-startup=false")
@AutoConfigureMockMvc
@Testcontainers
class BagApiIT {

    @Container @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Container @ServiceConnection
    static KafkaContainer kafka = new KafkaContainer("apache/kafka:3.8.0");

    @Autowired MockMvc mvc;

    @Test
    void journeyHidesTheAddressAndRebookIsIdempotent() throws Exception {
        mvc.perform(get("/bags/0176123456"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.passenger.hasHomeAddress").value(true))
                .andExpect(jsonPath("$.passenger.homeAddress").doesNotExist())
                .andExpect(jsonPath("$.legs[1].flightNo").value("EK201"));

        String body = "{\"fromFlight\":\"EK201\",\"toFlight\":\"EK205\"}";
        for (int i = 0; i < 2; i++) {   // the second call is a retry and must also succeed
            mvc.perform(post("/bags/0176123456/rebook").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("REROUTED"));
        }
        mvc.perform(get("/bags/0176123456")).andExpect(jsonPath("$.legs[1].flightNo").value("EK205"));
    }

    @Test
    void refusesACancelledFlight() throws Exception {
        mvc.perform(post("/bags/0176987654/rebook").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fromFlight\":\"EK201\",\"toFlight\":\"AI101\"}"))
                .andExpect(status().isConflict());
    }
}
