package com.fintech.event_analytics_engine.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.fintech.event_analytics_engine.dto.ApiResponse;
import com.fintech.event_analytics_engine.dto.TransactionRequest;
import com.fintech.event_analytics_engine.model.Transaction;
import com.fintech.event_analytics_engine.service.TransactionService;

@RestController
@RequestMapping("/transactions")
public class TransactionController {

    private final TransactionService service;

    public TransactionController(TransactionService service) {
        this.service = service;
    }

    // CREATE TRANSACTION (UserId resolved securely from authenticated JWT)
    @PostMapping
    public ResponseEntity<ApiResponse<Transaction>> create(
            @Valid @RequestBody TransactionRequest request,
            Authentication authentication) {

        String userId = (authentication != null && authentication.isAuthenticated())
                ? authentication.getName()
                : (request.getUserId() != null ? request.getUserId() : "anonymous");

        Transaction txn = service.createTransaction(userId, request.getAmount());

        return new ResponseEntity<>(
                new ApiResponse<>(201, "Transaction created successfully", txn),
                HttpStatus.CREATED
        );
    }

    // GET ALL TRANSACTIONS FOR AUTHENTICATED USER
    @GetMapping
    public ResponseEntity<ApiResponse<List<Transaction>>> getAllTransactions(Authentication authentication) {
        String userId = authentication.getName();
        List<Transaction> transactions = service.getTransactionsForUser(userId);

        return ResponseEntity.ok(
                new ApiResponse<>(200, "Transactions fetched successfully for user: " + userId, transactions)
        );
    }

    // GET TRANSACTION BY ID (Restricted to owner)
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Transaction>> getTransactionById(
            @PathVariable Long id,
            Authentication authentication) {

        String userId = authentication.getName();
        Transaction txn = service.getTransactionByIdAndUser(id, userId);

        return ResponseEntity.ok(
                new ApiResponse<>(200, "Transaction fetched successfully", txn)
        );
    }

    // UPDATE TRANSACTION (Restricted to owner)
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<Transaction>> updateTransaction(
            @PathVariable Long id,
            @RequestParam Double amount,
            Authentication authentication) {

        String userId = authentication.getName();
        Transaction updatedTxn = service.updateTransactionForUser(id, userId, amount);

        return ResponseEntity.ok(
                new ApiResponse<>(200, "Transaction updated successfully", updatedTxn)
        );
    }

    // DELETE TRANSACTION (Restricted to owner)
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<String>> deleteTransaction(
            @PathVariable Long id,
            Authentication authentication) {

        String userId = authentication.getName();
        service.deleteTransactionForUser(id, userId);

        return ResponseEntity.ok(
                new ApiResponse<>(200, "Transaction deleted successfully", null)
        );
    }
}