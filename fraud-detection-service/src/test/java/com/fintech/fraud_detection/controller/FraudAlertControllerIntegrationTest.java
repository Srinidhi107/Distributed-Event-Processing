package com.fintech.fraud_detection.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.fintech.fraud_detection.consumer.FraudConsumer;
import com.fintech.fraud_detection.event.TransactionCreatedEvent;
import com.fintech.fraud_detection.model.FraudAlert;
import com.fintech.fraud_detection.repository.FraudAlertRepository;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.springframework.kafka.test.context.EmbeddedKafka;

@SpringBootTest
@AutoConfigureMockMvc
@EmbeddedKafka(partitions = 1, topics = {"transaction-topic", "transaction-topic.DLT", "fraud-status-topic"})
class FraudAlertControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private FraudAlertRepository fraudAlertRepository;

    @Autowired
    private FraudConsumer fraudConsumer;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        fraudAlertRepository.deleteAll();
    }

    @Test
    void testFraudAlertLifecycleAndRestEndpoints() throws Exception {
        // 1. Simulate consuming a high-value transaction event ($25,000 > $10,000 threshold)
        TransactionCreatedEvent event = new TransactionCreatedEvent(999L, "suspicious_user", 25000.0);
        fraudConsumer.consume(event);

        // 2. Query GET /fraud-alerts -> Expect 1 alert returned
        mockMvc.perform(get("/fraud-alerts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].userId").value("suspicious_user"))
                .andExpect(jsonPath("$.data[0].amount").value(25000.0))
                .andExpect(jsonPath("$.data[0].status").value("FLAGGED"));

        // 3. Query GET /fraud-alerts/count?status=FLAGGED -> Expect count = 1
        mockMvc.perform(get("/fraud-alerts/count").param("status", "FLAGGED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(1));

        // 4. Query GET /fraud-alerts/transaction/999 -> Expect specific alert
        mockMvc.perform(get("/fraud-alerts/transaction/999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.transactionId").value(999));

        // 5. Update Status via PATCH /fraud-alerts/{id}/status?status=RESOLVED
        FraudAlert saved = fraudAlertRepository.findByTransactionId(999L).orElseThrow();
        mockMvc.perform(patch("/fraud-alerts/" + saved.getId() + "/status")
                        .param("status", "RESOLVED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("RESOLVED"));

        // 6. Verify count with status=FLAGGED is now 0
        mockMvc.perform(get("/fraud-alerts/count").param("status", "FLAGGED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(0));
    }
}
