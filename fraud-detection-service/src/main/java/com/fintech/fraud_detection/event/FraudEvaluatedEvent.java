package com.fintech.fraud_detection.event;

/**
 * =============================================================================
 * FRAUD EVALUATED EVENT (Kafka Event Payload for Bi-Directional Feedback)
 * =============================================================================
 * 
 * WHY THIS EVENT WAS ADDED:
 * In distributed event-driven systems, when the Fraud Microservice finishes
 * evaluating a payment, it must communicate its decision back to the Transaction Engine
 * asynchronously via Kafka on 'fraud-status-topic'.
 * 
 * WHAT THIS EVENT CARRIES:
 * - transactionId: ID of the evaluated payment
 * - userId: Account identifier
 * - amount: Payment value in USD
 * - status: Final verdict ("APPROVED", "UNDER_REVIEW", or "FLAGGED")
 * - riskScore: 0 - 100 calculated risk score
 * - ruleTriggered: Rule code(s) responsible for the decision
 * - reason: Detailed explanation for logs and UI status badges
 * =============================================================================
 */
public class FraudEvaluatedEvent {

    private Long transactionId;
    private String userId;
    private Double amount;
    private String status; // "APPROVED", "UNDER_REVIEW", or "FLAGGED"
    private Integer riskScore;
    private String ruleTriggered;
    private String reason;

    public FraudEvaluatedEvent() {}

    public FraudEvaluatedEvent(Long transactionId, String userId, Double amount, String status, String reason) {
        this(transactionId, userId, amount, status, reason, 0, "DEFAULT");
    }

    public FraudEvaluatedEvent(Long transactionId, String userId, Double amount, String status, String reason, Integer riskScore, String ruleTriggered) {
        this.transactionId = transactionId;
        this.userId = userId;
        this.amount = amount;
        this.status = status;
        this.reason = reason;
        this.riskScore = riskScore != null ? riskScore : 0;
        this.ruleTriggered = ruleTriggered != null ? ruleTriggered : "UNKNOWN";
    }

    public Long getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(Long transactionId) {
        this.transactionId = transactionId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public Double getAmount() {
        return amount;
    }

    public void setAmount(Double amount) {
        this.amount = amount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getRiskScore() {
        return riskScore;
    }

    public void setRiskScore(Integer riskScore) {
        this.riskScore = riskScore;
    }

    public String getRuleTriggered() {
        return ruleTriggered;
    }

    public void setRuleTriggered(String ruleTriggered) {
        this.ruleTriggered = ruleTriggered;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    @Override
    public String toString() {
        return "FraudEvaluatedEvent{" +
                "transactionId=" + transactionId +
                ", userId='" + userId + '\'' +
                ", amount=" + amount +
                ", status='" + status + '\'' +
                ", riskScore=" + riskScore +
                ", ruleTriggered='" + ruleTriggered + '\'' +
                ", reason='" + reason + '\'' +
                '}';
    }
}
