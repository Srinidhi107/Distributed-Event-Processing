package com.fintech.event_analytics_engine.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.fintech.event_analytics_engine.dto.LoginRequest;
import com.fintech.event_analytics_engine.dto.RegisterRequest;
import com.fintech.event_analytics_engine.dto.TransactionRequest;
import com.fintech.event_analytics_engine.kafka.TransactionProducer;
import com.fintech.event_analytics_engine.repository.TransactionRepository;
import com.fintech.event_analytics_engine.repository.UserRepository;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.springframework.kafka.test.context.EmbeddedKafka;

@SpringBootTest
@AutoConfigureMockMvc
@EmbeddedKafka(partitions = 1, topics = {"transaction-topic", "fraud-status-topic"})
class TransactionControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @MockitoBean
    private TransactionProducer transactionProducer;

    @BeforeEach
    void setUp() {
        transactionRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void testFullAuthAndTransactionLifecycle() throws Exception {
        // 1. Register User
        RegisterRequest registerReq = new RegisterRequest("john_doe", "john@example.com", "password123");
        MvcResult registerResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(registerReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statusCode").value(201))
                .andExpect(jsonPath("$.data.username").value("john_doe"))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();

        // 2. Login User to get JWT
        LoginRequest loginReq = new LoginRequest("john_doe", "password123");
        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();

        String responseBody = loginResult.getResponse().getContentAsString();
        String token = objectMapper.readTree(responseBody).get("data").get("token").asText();

        // 3. Attempt to access /transactions without Token -> Expect 403 Forbidden
        mockMvc.perform(get("/transactions"))
                .andExpect(status().isForbidden());

        // 4. Create Transaction with Bearer Token -> Expect 201 Created
        TransactionRequest txnReq = new TransactionRequest(15000.0);
        mockMvc.perform(post("/transactions")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(txnReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statusCode").value(201))
                .andExpect(jsonPath("$.data.userId").value("john_doe"))
                .andExpect(jsonPath("$.data.amount").value(15000.0));

        // 5. Get Transactions with Bearer Token -> Expect 200 OK with 1 item
        mockMvc.perform(get("/transactions")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].userId").value("john_doe"))
                .andExpect(jsonPath("$.data[0].amount").value(15000.0));
    }
}
