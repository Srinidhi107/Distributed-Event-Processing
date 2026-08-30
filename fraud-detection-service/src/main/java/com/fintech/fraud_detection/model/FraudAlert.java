package com.fintech.fraud_detection.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "fraud_alerts")
public class FraudAlert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long transactionId;

    @Column(nullable = false)
    private String userId;

    @Column(nullable = false)
    private Double amount;

    @Column(nullable = false)
    private String fraudReason;

    @Column(nullable = false)
    private String status;

    /**
     * Composite Risk Score (0 to 100) calculated by FraudRuleEvaluator.
     * Higher score indicates higher probability of malicious behavior.
     */
    @Column(nullable = false)
    private Integer riskScore;

    /**
     * Identifier of the rule or combination of rules that triggered the alert
     * (e.g. "HIGH_AMOUNT", "VELOCITY_BURST", "CUMULATIVE_VOLUME", "MICRO_CARD_PROBING").
     */
    @Column(nullable = false)
    private String ruleTriggered;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    public FraudAlert() {
        this.createdAt = LocalDateTime.now();
        this.riskScore = 0;
        this.ruleTriggered = "MANUAL";
    }

    public FraudAlert(Long transactionId, String userId, Double amount, String fraudReason, String status) {
        this.transactionId = transactionId;
        this.userId = userId;
        this.amount = amount;
        this.fraudReason = fraudReason;
        this.status = status;
        this.riskScore = 80;
        this.ruleTriggered = "HIGH_AMOUNT";
        this.createdAt = LocalDateTime.now();
    }

    public FraudAlert(Long transactionId, String userId, Double amount, String fraudReason, String status, Integer riskScore, String ruleTriggered) {
        this.transactionId = transactionId;
        this.userId = userId;
        this.amount = amount;
        this.fraudReason = fraudReason;
        this.status = status;
        this.riskScore = riskScore != null ? riskScore : 0;
        this.ruleTriggered = ruleTriggered != null ? ruleTriggered : "UNKNOWN";
        this.createdAt = LocalDateTime.now();
    }

    // ===== Getters and Setters =====

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getFraudReason() {
        return fraudReason;
    }

    public void setFraudReason(String fraudReason) {
        this.fraudReason = fraudReason;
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

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public String toString() {
        return "FraudAlert{" +
                "id=" + id +
                ", transactionId=" + transactionId +
                ", userId='" + userId + '\'' +
                ", amount=" + amount +
                ", fraudReason='" + fraudReason + '\'' +
                ", status='" + status + '\'' +
                ", riskScore=" + riskScore +
                ", ruleTriggered='" + ruleTriggered + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}
