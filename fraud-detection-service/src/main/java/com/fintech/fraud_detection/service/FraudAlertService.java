package com.fintech.fraud_detection.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fintech.fraud_detection.event.FraudEvaluatedEvent;
import com.fintech.fraud_detection.event.TransactionCreatedEvent;
import com.fintech.fraud_detection.exception.FraudAlertNotFoundException;
import com.fintech.fraud_detection.model.FraudAlert;
import com.fintech.fraud_detection.producer.FraudStatusProducer;
import com.fintech.fraud_detection.repository.FraudAlertRepository;

import java.util.List;
import java.util.Optional;

/**
 * =============================================================================
 * FRAUD ALERT SERVICE (Core Incident Management & Evaluation Coordinator)
 * =============================================================================
 * 
 * WHY THIS SERVICE WAS DESIGNED:
 * Serves as the central business logic layer for the Fraud Detection Microservice.
 * Orchestrates multi-rule risk evaluation, persists incident alerts to PostgreSQL,
 * and publishes bi-directional feedback decisions back to the Kafka event pipeline.
 * 
 * WHAT IT DOES:
 * 1. Evaluates incoming TransactionCreatedEvents using FraudRuleEvaluator.
 * 2. If risk is elevated (FLAGGED or UNDER_REVIEW), creates and stores a FraudAlert entity.
 * 3. Publishes a FraudEvaluatedEvent with risk score and rule breakdown to 'fraud-status-topic'.
 * 4. Provides query & triage APIs for Fraud Compliance Analysts (filter, count, status update).
 * =============================================================================
 */
@Service
public class FraudAlertService {

    private static final Logger logger = LoggerFactory.getLogger(FraudAlertService.class);

    private final FraudAlertRepository repository;
    private final FraudStatusProducer statusProducer;
    private final FraudRuleEvaluator ruleEvaluator;

    public FraudAlertService(FraudAlertRepository repository, FraudStatusProducer statusProducer, FraudRuleEvaluator ruleEvaluator) {
        this.repository = repository;
        this.statusProducer = statusProducer;
        this.ruleEvaluator = ruleEvaluator;
    }

    /**
     * Evaluates a newly created transaction through the multi-rule risk engine.
     * 
     * @param event TransactionCreatedEvent consumed from Kafka 'transaction-topic'
     * @return Optional<FraudAlert> if alert was generated, empty if transaction is approved
     */
    @Transactional
    public Optional<FraudAlert> evaluateAndRecord(TransactionCreatedEvent event) {
        logger.info("Evaluating transaction id: {}, user: {}, amount: {}", 
                event.getId(), event.getUserId(), event.getAmount());

        // Guard against duplicate Kafka processing (Idempotency check)
        if (event.getId() != null && repository.existsByTransactionId(event.getId())) {
            logger.warn("Transaction id {} has already been evaluated for fraud. Skipping duplicate.", event.getId());
            return repository.findByTransactionId(event.getId());
        }

        // Run multi-rule evaluation across high amount, velocity burst, cumulative volume, and card probing
        FraudRuleEvaluator.RuleEvaluationResult evalResult = ruleEvaluator.evaluateTransaction(
                event.getId(),
                event.getUserId(),
                event.getAmount()
        );

        // If the decision is FLAGGED or UNDER_REVIEW, persist a formal security alert for analysts
        if ("FLAGGED".equals(evalResult.decision()) || "UNDER_REVIEW".equals(evalResult.decision())) {
            FraudAlert alert = new FraudAlert(
                    event.getId(),
                    event.getUserId(),
                    event.getAmount(),
                    evalResult.fraudReason(),
                    evalResult.decision(),
                    evalResult.riskScore(),
                    evalResult.ruleTriggered()
            );

            FraudAlert savedAlert = repository.save(alert);
            logger.warn("🚨 [FRAUD ALERT CREATED] Alert ID: #{} for TX #{}, Decision: {}, Risk Score: {}/100, Rule: {}", 
                    savedAlert.getId(), event.getId(), evalResult.decision(), evalResult.riskScore(), evalResult.ruleTriggered());

            // Bi-directional Kafka Feedback: Notify Transaction Service of the decision
            statusProducer.publishStatusEvent(new FraudEvaluatedEvent(
                    event.getId(),
                    event.getUserId(),
                    event.getAmount(),
                    evalResult.decision(),
                    evalResult.fraudReason(),
                    evalResult.riskScore(),
                    evalResult.ruleTriggered()
            ));

            return Optional.of(savedAlert);
        }

        // Otherwise transaction is evaluated as clean (APPROVED)
        logger.info("✅ Transaction id: {} passed risk evaluation (Risk Score: {}/100)", 
                event.getId(), evalResult.riskScore());

        // Bi-directional Kafka Feedback: Notify Transaction Service that transaction is APPROVED
        statusProducer.publishStatusEvent(new FraudEvaluatedEvent(
                event.getId(),
                event.getUserId(),
                event.getAmount(),
                "APPROVED",
                evalResult.fraudReason(),
                evalResult.riskScore(),
                evalResult.ruleTriggered()
        ));

        return Optional.empty();
    }

    /**
     * Retrieves all fraud alerts with optional status or userId filtering.
     */
    public List<FraudAlert> getAllAlerts(String status, String userId) {
        if (status != null && !status.isBlank()) {
            return repository.findByStatus(status.toUpperCase());
        }
        if (userId != null && !userId.isBlank()) {
            return repository.findByUserId(userId);
        }
        return repository.findAll();
    }

    /**
     * Retrieves a single fraud alert by its database ID.
     */
    public FraudAlert getAlertById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new FraudAlertNotFoundException(id));
    }

    /**
     * Retrieves a fraud alert associated with a specific transaction ID.
     */
    public FraudAlert getAlertByTransactionId(Long transactionId) {
        return repository.findByTransactionId(transactionId)
                .orElseThrow(() -> new FraudAlertNotFoundException(
                        "No fraud alert found for transaction id: " + transactionId));
    }

    /**
     * Counts the total number of alerts, optionally filtered by status (FLAGGED, UNDER_REVIEW, RESOLVED).
     */
    public long countAlerts(String status) {
        if (status != null && !status.isBlank()) {
            return repository.countByStatus(status.toUpperCase());
        }
        return repository.count();
    }

    /**
     * Updates the status of an alert (e.g. from FLAGGED -> UNDER_REVIEW -> RESOLVED) during analyst triage.
     */
    @Transactional
    public FraudAlert updateAlertStatus(Long id, String newStatus) {
        FraudAlert alert = getAlertById(id);
        alert.setStatus(newStatus.toUpperCase());
        FraudAlert updated = repository.save(alert);
        logger.info("Updated fraud alert id {} status to {}", id, newStatus.toUpperCase());
        return updated;
    }
}
