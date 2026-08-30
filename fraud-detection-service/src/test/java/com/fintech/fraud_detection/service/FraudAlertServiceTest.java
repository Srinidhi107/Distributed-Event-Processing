package com.fintech.fraud_detection.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.fintech.fraud_detection.event.FraudEvaluatedEvent;
import com.fintech.fraud_detection.event.TransactionCreatedEvent;
import com.fintech.fraud_detection.model.FraudAlert;
import com.fintech.fraud_detection.producer.FraudStatusProducer;
import com.fintech.fraud_detection.repository.FraudAlertRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit test suite for FraudAlertService and Multi-Rule Fraud Evaluation Engine.
 */
@ExtendWith(MockitoExtension.class)
class FraudAlertServiceTest {

    @Mock
    private FraudAlertRepository repository;

    @Mock
    private FraudStatusProducer statusProducer;

    @Spy
    private FraudRuleEvaluator ruleEvaluator;

    @InjectMocks
    private FraudAlertService service;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(ruleEvaluator, "highAmountThreshold", 10000.0);
        ReflectionTestUtils.setField(ruleEvaluator, "hourlyCumulativeThreshold", 20000.0);
    }

    @Test
    void evaluateAndRecord_WhenSingleAmountExceedsThreshold_ShouldFlagAndSaveAlert() {
        TransactionCreatedEvent event = new TransactionCreatedEvent(101L, "user_alice", 15000.0);

        when(repository.existsByTransactionId(101L)).thenReturn(false);
        FraudAlert savedAlert = new FraudAlert(101L, "user_alice", 15000.0, "Reason", "FLAGGED", 75, "HIGH_AMOUNT");
        savedAlert.setId(1L);
        when(repository.save(any(FraudAlert.class))).thenReturn(savedAlert);

        Optional<FraudAlert> result = service.evaluateAndRecord(event);

        assertTrue(result.isPresent());
        assertEquals("FLAGGED", result.get().getStatus());
        verify(repository, times(1)).save(any(FraudAlert.class));

        // Verify Kafka bi-directional status event
        ArgumentCaptor<FraudEvaluatedEvent> eventCaptor = ArgumentCaptor.forClass(FraudEvaluatedEvent.class);
        verify(statusProducer, times(1)).publishStatusEvent(eventCaptor.capture());
        assertEquals("FLAGGED", eventCaptor.getValue().getStatus());
        assertEquals(101L, eventCaptor.getValue().getTransactionId());
    }

    @Test
    void evaluateAndRecord_WhenNormalAmount_ShouldApproveTransaction() {
        TransactionCreatedEvent event = new TransactionCreatedEvent(102L, "user_bob", 500.0);

        when(repository.existsByTransactionId(102L)).thenReturn(false);

        Optional<FraudAlert> result = service.evaluateAndRecord(event);

        assertTrue(result.isEmpty());
        verify(repository, never()).save(any(FraudAlert.class));

        ArgumentCaptor<FraudEvaluatedEvent> eventCaptor = ArgumentCaptor.forClass(FraudEvaluatedEvent.class);
        verify(statusProducer, times(1)).publishStatusEvent(eventCaptor.capture());
        assertEquals("APPROVED", eventCaptor.getValue().getStatus());
        assertEquals(102L, eventCaptor.getValue().getTransactionId());
    }

    @Test
    void evaluateAndRecord_WhenVelocityBurstAttacked_ShouldTriggerVelocityRule() {
        String botUser = "bot_user_99";
        when(repository.existsByTransactionId(any())).thenReturn(false);
        when(repository.save(any(FraudAlert.class))).thenAnswer(i -> i.getArgument(0));

        // Send 3 transactions
        service.evaluateAndRecord(new TransactionCreatedEvent(201L, botUser, 300.0));
        service.evaluateAndRecord(new TransactionCreatedEvent(202L, botUser, 350.0));
        service.evaluateAndRecord(new TransactionCreatedEvent(203L, botUser, 400.0));

        // 4th rapid transaction in 10 seconds -> triggers Velocity Burst
        Optional<FraudAlert> fourthResult = service.evaluateAndRecord(new TransactionCreatedEvent(204L, botUser, 450.0));

        // Should flag or put under review due to velocity
        ArgumentCaptor<FraudEvaluatedEvent> captor = ArgumentCaptor.forClass(FraudEvaluatedEvent.class);
        verify(statusProducer, atLeast(4)).publishStatusEvent(captor.capture());

        FraudEvaluatedEvent lastEvent = captor.getValue();
        assertTrue(lastEvent.getRuleTriggered().contains("VELOCITY_BURST") || lastEvent.getRiskScore() >= 30);
    }

    @Test
    void evaluateAndRecord_WhenDuplicateTransaction_ShouldSkipSaving() {
        TransactionCreatedEvent event = new TransactionCreatedEvent(101L, "user_alice", 15000.0);

        when(repository.existsByTransactionId(101L)).thenReturn(true);
        FraudAlert existingAlert = new FraudAlert(101L, "user_alice", 15000.0, "Existing", "FLAGGED");
        when(repository.findByTransactionId(101L)).thenReturn(Optional.of(existingAlert));

        Optional<FraudAlert> result = service.evaluateAndRecord(event);

        assertTrue(result.isPresent());
        verify(repository, never()).save(any(FraudAlert.class));
    }

    @Test
    void updateAlertStatus_ShouldChangeStatusToResolved() {
        FraudAlert alert = new FraudAlert(101L, "user_alice", 15000.0, "Reason", "FLAGGED");
        alert.setId(1L);

        when(repository.findById(1L)).thenReturn(Optional.of(alert));
        when(repository.save(any(FraudAlert.class))).thenReturn(alert);

        FraudAlert updated = service.updateAlertStatus(1L, "RESOLVED");

        assertNotNull(updated);
        assertEquals("RESOLVED", updated.getStatus());
        verify(repository, times(1)).save(alert);
    }
}
