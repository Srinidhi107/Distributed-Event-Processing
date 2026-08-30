package com.fintech.fraud_detection.exception;

public class FraudAlertNotFoundException extends RuntimeException {

    public FraudAlertNotFoundException(Long id) {
        super("Fraud alert not found with id: " + id);
    }

    public FraudAlertNotFoundException(String message) {
        super(message);
    }
}
