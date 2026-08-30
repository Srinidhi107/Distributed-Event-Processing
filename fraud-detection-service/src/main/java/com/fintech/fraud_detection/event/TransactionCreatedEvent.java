package com.fintech.fraud_detection.event;

public class TransactionCreatedEvent {

    private Long id;
    private String userId;
    private Double amount;

    public TransactionCreatedEvent() {}

    public TransactionCreatedEvent(Long id, String userId, Double amount) {
        this.id = id;
        this.userId = userId;
        this.amount = amount;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    @Override
    public String toString() {
        return "TransactionCreatedEvent{" +
                "id=" + id +
                ", userId='" + userId + '\'' +
                ", amount=" + amount +
                '}';
    }
}