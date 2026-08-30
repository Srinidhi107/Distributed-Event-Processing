package com.fintech.event_analytics_engine.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fintech.event_analytics_engine.event.TransactionCreatedEvent;
import com.fintech.event_analytics_engine.exception.TransactionNotFoundException;
import com.fintech.event_analytics_engine.kafka.TransactionProducer;
import com.fintech.event_analytics_engine.model.Transaction;
import com.fintech.event_analytics_engine.repository.TransactionRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository repository;

    @Mock
    private TransactionProducer producer;

    @InjectMocks
    private TransactionService service;

    private Transaction sampleTxn;

    @BeforeEach
    void setUp() {
        sampleTxn = new Transaction("user1", 5000.0, "PENDING");
        sampleTxn.setId(100L);
    }

    @Test
    void createTransaction_ShouldSaveTransactionWithPendingStatusAndPublishKafkaEvent() {
        when(repository.save(any(Transaction.class))).thenAnswer(invocation -> {
            Transaction t = invocation.getArgument(0);
            t.setId(100L);
            return t;
        });

        Transaction result = service.createTransaction("user1", 5000.0);

        assertNotNull(result);
        assertEquals(100L, result.getId());
        assertEquals("user1", result.getUserId());
        assertEquals(5000.0, result.getAmount());
        assertEquals("PENDING", result.getStatus());

        // Verify Kafka event published
        ArgumentCaptor<TransactionCreatedEvent> eventCaptor = ArgumentCaptor.forClass(TransactionCreatedEvent.class);
        verify(producer, times(1)).publishEvent(eventCaptor.capture());

        TransactionCreatedEvent capturedEvent = eventCaptor.getValue();
        assertEquals(100L, capturedEvent.getId());
        assertEquals("user1", capturedEvent.getUserId());
        assertEquals(5000.0, capturedEvent.getAmount());
    }

    @Test
    void updateTransactionStatus_ShouldUpdateStatusToApproved() {
        when(repository.findById(100L)).thenReturn(Optional.of(sampleTxn));
        when(repository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Transaction updated = service.updateTransactionStatus(100L, "APPROVED");

        assertNotNull(updated);
        assertEquals("APPROVED", updated.getStatus());
        verify(repository, times(1)).save(sampleTxn);
    }

    @Test
    void updateTransactionStatus_ShouldUpdateStatusToFlagged() {
        when(repository.findById(100L)).thenReturn(Optional.of(sampleTxn));
        when(repository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Transaction updated = service.updateTransactionStatus(100L, "FLAGGED");

        assertNotNull(updated);
        assertEquals("FLAGGED", updated.getStatus());
        verify(repository, times(1)).save(sampleTxn);
    }

    @Test
    void getTransactionsForUser_ShouldReturnUserTransactions() {
        when(repository.findByUserId("user1")).thenReturn(List.of(sampleTxn));

        List<Transaction> transactions = service.getTransactionsForUser("user1");

        assertEquals(1, transactions.size());
        assertEquals("user1", transactions.get(0).getUserId());
        verify(repository, times(1)).findByUserId("user1");
    }

    @Test
    void getTransactionByIdAndUser_WhenFound_ShouldReturnTransaction() {
        when(repository.findByIdAndUserId(100L, "user1")).thenReturn(Optional.of(sampleTxn));

        Transaction result = service.getTransactionByIdAndUser(100L, "user1");

        assertNotNull(result);
        assertEquals(100L, result.getId());
    }

    @Test
    void getTransactionByIdAndUser_WhenNotFound_ShouldThrowException() {
        when(repository.findByIdAndUserId(999L, "user1")).thenReturn(Optional.empty());

        assertThrows(TransactionNotFoundException.class,
                () -> service.getTransactionByIdAndUser(999L, "user1"));
    }

    @Test
    void updateTransactionForUser_ShouldUpdateAndPublishKafkaEvent() {
        when(repository.findByIdAndUserId(100L, "user1")).thenReturn(Optional.of(sampleTxn));
        when(repository.save(any(Transaction.class))).thenReturn(sampleTxn);

        Transaction updated = service.updateTransactionForUser(100L, "user1", 7500.0);

        assertNotNull(updated);
        assertEquals(7500.0, updated.getAmount());
        verify(repository, times(1)).save(sampleTxn);
        verify(producer, times(1)).publishEvent(any(TransactionCreatedEvent.class));
    }

    @Test
    void deleteTransactionForUser_ShouldDeleteWhenFound() {
        when(repository.findByIdAndUserId(100L, "user1")).thenReturn(Optional.of(sampleTxn));

        service.deleteTransactionForUser(100L, "user1");

        verify(repository, times(1)).delete(sampleTxn);
    }
}
