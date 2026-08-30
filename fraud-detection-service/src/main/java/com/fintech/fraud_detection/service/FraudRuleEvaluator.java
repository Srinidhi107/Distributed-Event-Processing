package com.fintech.fraud_detection.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * =============================================================================
 * FRAUD RULE EVALUATOR (Multi-Rule Real-Time Risk Engine)
 * =============================================================================
 * 
 * WHY THIS CLASS WAS ADDED:
 * Real-world fintech platforms (e.g. Visa, Stripe Radar, PayPal) do not rely on
 * a single static number (like $10,000) to flag fraud. Fraudsters easily bypass
 * single-amount checks by splitting transactions (smurfing) or launching rapid-fire
 * automated bot attacks.
 * 
 * WHAT THIS CLASS DOES:
 * Analyzes incoming transactions in real-time against 4 distinct financial fraud rules,
 * computes a dynamic composite Risk Score (0 - 100%), and outputs an actionable
 * fraud decision (APPROVED, UNDER_REVIEW, or FLAGGED).
 * 
 * THE 4 DETECTION RULES:
 * 1. High Single Amount Rule: Flags individual payments exceeding $10,000.
 * 2. Rapid-Fire Velocity Burst Rule: Flags > 3 transactions within 60 seconds (Bot attack).
 * 3. Cumulative Volume Spike Rule: Flags > $20,000 spent within 1 hour (Account Drain / Smurfing).
 * 4. Micro-Payment Probing Rule: Flags repeated micro-charges under $2.00 (Stolen card testing).
 * =============================================================================
 */
@Service
public class FraudRuleEvaluator {

    private static final Logger logger = LoggerFactory.getLogger(FraudRuleEvaluator.class);

    // Configurable safety threshold for single high-value transactions
    @Value("${fraud.threshold.amount:10000.0}")
    private double highAmountThreshold;

    // Configurable threshold for cumulative 1-hour spending limit
    @Value("${fraud.threshold.hourly-cumulative:20000.0}")
    private double hourlyCumulativeThreshold;

    // In-memory sliding-window history per user for fast, sub-millisecond fraud evaluation
    private final Map<String, List<TransactionHistoryRecord>> userActivityWindows = new ConcurrentHashMap<>();

    /**
     * Data Transfer Object representing the outcome of the multi-rule evaluation.
     */
    public record RuleEvaluationResult(
            String decision,       // "APPROVED", "UNDER_REVIEW", or "FLAGGED"
            int riskScore,         // 0 to 100 composite risk score
            String ruleTriggered,  // Primary rule code (e.g. "VELOCITY_BURST", "HIGH_AMOUNT")
            String fraudReason     // Human-readable explanation for compliance and analyst audits
    ) {}

    /**
     * Internal timestamped record to track a user's transaction history in sliding time windows.
     */
    public record TransactionHistoryRecord(
            Long transactionId,
            Double amount,
            LocalDateTime timestamp
    ) {}

    /**
     * Evaluates a transaction through all 4 fraud detection rules and returns a composite result.
     * 
     * @param transactionId unique transaction ID
     * @param userId username or account identifier
     * @param amount payment amount in USD
     * @return RuleEvaluationResult containing decision, riskScore, ruleTriggered, and reason
     */
    public RuleEvaluationResult evaluateTransaction(Long transactionId, String userId, Double amount) {
        LocalDateTime now = LocalDateTime.now();
        List<TransactionHistoryRecord> history = userActivityWindows.computeIfAbsent(userId, k -> new CopyOnWriteArrayList<>());

        // Clean up records older than 1 hour to keep memory bounded and fast
        history.removeIf(record -> record.timestamp().isBefore(now.minusHours(1)));

        int computedRiskScore = 0;
        List<String> triggeredRules = new ArrayList<>();
        List<String> reasonDetails = new ArrayList<>();

        // ---------------------------------------------------------------------
        // RULE 1: Single High-Value Transaction Check
        // WHY: Protects against unauthorized large wire transfers and account takeovers.
        // ---------------------------------------------------------------------
        if (amount >= highAmountThreshold) {
            computedRiskScore += 75;
            triggeredRules.add("HIGH_AMOUNT");
            reasonDetails.add(String.format("Single amount ($%,.2f) exceeds $%,.2f safety threshold", amount, highAmountThreshold));
        }

        // ---------------------------------------------------------------------
        // RULE 2: Rapid-Fire Velocity Burst Check (Sliding 60-Second Window)
        // WHY: Detects automated card stuffing scripts or bot attacks testing multiple charges.
        // ---------------------------------------------------------------------
        long recent60sCount = history.stream()
                .filter(r -> r.timestamp().isAfter(now.minusSeconds(60)))
                .count();

        if (recent60sCount >= 3) {
            computedRiskScore += 65;
            triggeredRules.add("VELOCITY_BURST");
            reasonDetails.add(String.format("High frequency: %d transactions in under 60 seconds (Bot / Card-Stuffing pattern)", recent60sCount + 1));
        }

        // ---------------------------------------------------------------------
        // RULE 3: Cumulative 1-Hour Spending Limit Check (Smurfing / Structuring)
        // WHY: Prevents fraudsters from bypassing the $10k rule by sending multiple $9k payments.
        // ---------------------------------------------------------------------
        double pastHourTotal = history.stream()
                .mapToDouble(TransactionHistoryRecord::amount)
                .sum();
        double projectedHourTotal = pastHourTotal + amount;

        if (projectedHourTotal >= hourlyCumulativeThreshold && amount < highAmountThreshold) {
            computedRiskScore += 65;
            triggeredRules.add("CUMULATIVE_VOLUME");
            reasonDetails.add(String.format("Hourly cumulative volume ($%,.2f) exceeds $%,.2f limit (Smurfing / Drain pattern)",
                    projectedHourTotal, hourlyCumulativeThreshold));
        }

        // ---------------------------------------------------------------------
        // RULE 4: Micro-Payment Card Probing Check
        // WHY: Fraudsters test stolen card validity with small $0.50 - $2.00 charges before big hits.
        // ---------------------------------------------------------------------
        if (amount <= 2.00) {
            long microCount = history.stream()
                    .filter(r -> r.amount() <= 2.00 && r.timestamp().isAfter(now.minusMinutes(10)))
                    .count();
            if (microCount >= 2) {
                computedRiskScore += 45;
                triggeredRules.add("MICRO_CARD_PROBING");
                reasonDetails.add(String.format("Repeated micro-payments (<= $2.00) detected: %d micro-probes in 10 mins", microCount + 1));
            }
        }

        // Cap risk score between 0 and 100
        int finalRiskScore = Math.min(100, computedRiskScore);

        // Record this transaction into the user's active sliding window history
        history.add(new TransactionHistoryRecord(transactionId, amount, now));

        // ---------------------------------------------------------------------
        // DECISION LOGIC:
        // Score >= 60 -> FLAGGED (High risk, immediate security hold)
        // Score >= 30 -> UNDER_REVIEW (Medium risk, flagged for analyst inspection)
        // Score <  30 -> APPROVED (Clean, low risk)
        // ---------------------------------------------------------------------
        String decision;
        String primaryRule = triggeredRules.isEmpty() ? "NONE" : String.join(" + ", triggeredRules);
        String finalReason;

        if (finalRiskScore >= 60) {
            decision = "FLAGGED";
            finalReason = String.join(" | ", reasonDetails);
        } else if (finalRiskScore >= 30) {
            decision = "UNDER_REVIEW";
            finalReason = "Elevated Risk: " + String.join(" | ", reasonDetails);
        } else {
            decision = "APPROVED";
            finalReason = "Transaction evaluated as safe (Low risk score: " + finalRiskScore + "/100)";
        }

        logger.info("Fraud Evaluation Result for TX #{}: user={}, amount={}, riskScore={}/100, decision={}, rule={}",
                transactionId, userId, amount, finalRiskScore, decision, primaryRule);

        return new RuleEvaluationResult(decision, finalRiskScore, primaryRule, finalReason);
    }
}
