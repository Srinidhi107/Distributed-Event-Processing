package com.fintech.fraud_detection.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.fintech.fraud_detection.dto.ApiResponse;
import com.fintech.fraud_detection.model.FraudAlert;
import com.fintech.fraud_detection.service.FraudAlertService;

import java.util.List;

@RestController
@RequestMapping("/fraud-alerts")
@CrossOrigin(origins = "*", allowedHeaders = "*")
public class FraudAlertController {

    private final FraudAlertService service;

    public FraudAlertController(FraudAlertService service) {
        this.service = service;
    }

    // GET ALL ALERTS (with optional filters: ?status=FLAGGED or ?userId=user_123)
    @GetMapping
    public ResponseEntity<ApiResponse<List<FraudAlert>>> getAllAlerts(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String userId) {
        List<FraudAlert> alerts = service.getAllAlerts(status, userId);
        return ResponseEntity.ok(new ApiResponse<>(200, "Fraud alerts retrieved successfully", alerts));
    }

    // GET ALERT BY ID
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<FraudAlert>> getAlertById(@PathVariable Long id) {
        FraudAlert alert = service.getAlertById(id);
        return ResponseEntity.ok(new ApiResponse<>(200, "Fraud alert retrieved successfully", alert));
    }

    // GET ALERT BY TRANSACTION ID
    @GetMapping("/transaction/{transactionId}")
    public ResponseEntity<ApiResponse<FraudAlert>> getAlertByTransactionId(@PathVariable Long transactionId) {
        FraudAlert alert = service.getAlertByTransactionId(transactionId);
        return ResponseEntity.ok(new ApiResponse<>(200, "Fraud alert retrieved for transaction", alert));
    }

    // GET TOTAL ALERT COUNT (with optional filter: ?status=FLAGGED)
    @GetMapping("/count")
    public ResponseEntity<ApiResponse<Long>> getAlertCount(@RequestParam(required = false) String status) {
        long count = service.countAlerts(status);
        return ResponseEntity.ok(new ApiResponse<>(200, "Fraud alert count retrieved", count));
    }

    // UPDATE ALERT STATUS (e.g. PATCH /fraud-alerts/1/status?status=RESOLVED)
    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<FraudAlert>> updateStatus(
            @PathVariable Long id,
            @RequestParam String status) {
        FraudAlert updated = service.updateAlertStatus(id, status);
        return ResponseEntity.ok(new ApiResponse<>(200, "Fraud alert status updated to " + status.toUpperCase(), updated));
    }
}
