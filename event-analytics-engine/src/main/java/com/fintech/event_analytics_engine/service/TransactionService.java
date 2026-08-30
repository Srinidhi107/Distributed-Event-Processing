package com.fintech.event_analytics_engine.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fintech.event_analytics_engine.event.TransactionCreatedEvent;
import com.fintech.event_analytics_engine.exception.TransactionNotFoundException;
import com.fintech.event_analytics_engine.kafka.TransactionProducer;
import com.fintech.event_analytics_engine.model.Transaction;
import com.fintech.event_analytics_engine.repository.TransactionRepository;

import java.util.List;

@Service
public class TransactionService {

    private static final Logger logger = LoggerFactory.getLogger(TransactionService.class);

    private final TransactionRepository repository;
    private final TransactionProducer producer;

    public TransactionService(TransactionRepository repository,
                              TransactionProducer producer) {
        this.repository = repository;
        this.producer = producer;
    }

    @Transactional
    public Transaction createTransaction(String userId, Double amount) {
        logger.info("Creating transaction for user: {}, amount: {}", userId, amount);

        // Initial state is PENDING until evaluated by Fraud Detection Service
        Transaction txn = new Transaction(userId, amount, "PENDING");
        Transaction saved = repository.save(txn);

        TransactionCreatedEvent event = new TransactionCreatedEvent(
                saved.getId(),
                saved.getUserId(),
                saved.getAmount()
        );

        producer.publishEvent(event);
        logger.info("Published TransactionCreatedEvent to Kafka for transaction id: {}", saved.getId());

        return saved;
    }

    @Transactional
    public Transaction updateTransactionStatus(Long transactionId, String status) {
        logger.info("Updating transaction status: id={}, newStatus={}", transactionId, status);

        Transaction txn = repository.findById(transactionId)
                .orElseThrow(() -> new TransactionNotFoundException(transactionId));

        txn.setStatus(status.toUpperCase());
        Transaction updated = repository.save(txn);
        logger.info("Successfully updated transaction id {} status to {}", transactionId, status.toUpperCase());

        return updated;
    }

    public List<Transaction> getTransactionsForUser(String userId) {
        logger.info("Fetching transactions for user: {}", userId);
        return repository.findByUserId(userId);
    }

    public Transaction getTransactionByIdAndUser(Long id, String userId) {
        logger.info("Fetching transaction id: {} for user: {}", id, userId);
        return repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new TransactionNotFoundException(id));
    }

    @Transactional
    public Transaction updateTransactionForUser(Long id, String userId, Double amount) {
        logger.info("Updating transaction id: {} for user: {}", id, userId);

        Transaction txn = repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new TransactionNotFoundException(id));

        txn.setAmount(amount);
        Transaction updated = repository.save(txn);

        // Publish update event to Kafka
        producer.publishEvent(new TransactionCreatedEvent(
                updated.getId(),
                updated.getUserId(),
                updated.getAmount()
        ));

        return updated;
    }

    @Transactional
    public void deleteTransactionForUser(Long id, String userId) {
        logger.info("Deleting transaction id: {} for user: {}", id, userId);

        Transaction txn = repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new TransactionNotFoundException(id));

        repository.delete(txn);
    }

    // Admin / Generic Fetch Methods
    public List<Transaction> getAllTransactions() {
        logger.info("Fetching all transactions");
        return repository.findAll();
    }

    public Transaction getTransactionById(Long id) {
        logger.info("Fetching transaction with id {}", id);
        return repository.findById(id)
                .orElseThrow(() -> new TransactionNotFoundException(id));
    }

    public Transaction updateTransaction(Long id, Double amount) {
        logger.info("Updating transaction with id {}", id);
        Transaction txn = repository.findById(id)
                .orElseThrow(() -> new TransactionNotFoundException(id));

        txn.setAmount(amount);
        return repository.save(txn);
    }

    public void deleteTransaction(Long id) {
        logger.info("Deleting transaction with id {}", id);
        if (!repository.existsById(id)) {
            throw new TransactionNotFoundException(id);
        }
        repository.deleteById(id);
    }
}