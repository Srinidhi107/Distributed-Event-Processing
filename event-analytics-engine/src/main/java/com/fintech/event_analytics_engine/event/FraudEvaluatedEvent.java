package com.fintech.event_analytics_engine.event;

/**
 * =============================================================================
 * FRAUD EVALUATED EVENT (Kafka Event Payload received on fraud-status-topic)
 * =============================================================================
 * 
 * WHY THIS EVENT WAS ADDED:
 * Mirrors the event published by the Fraud Microservice so Jackson can seamlessly
 * deserialize Kafka messages from 'fraud-status-topic' back into Java objects.
 * 
 * WHAT THIS EVENT CARRIES:
 * - transactionId: ID of the transaction to update in PostgreSQL
 * - userId: Owner username
 * - amount: Payment value in USD
 * - status: Evaluation verdict ("APPROVED", "UNDER_REVIEW", or "FLAGGED")
 * - riskScore: 0 to 100 calculated risk score
 * - ruleTriggered: Rule(s) triggered during evaluation
 * - reason: Explanation string for audit logging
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
