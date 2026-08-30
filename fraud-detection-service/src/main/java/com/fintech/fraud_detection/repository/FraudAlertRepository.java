package com.fintech.fraud_detection.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.fintech.fraud_detection.model.FraudAlert;

import java.util.List;
import java.util.Optional;

@Repository
public interface FraudAlertRepository extends JpaRepository<FraudAlert, Long> {

    Optional<FraudAlert> findByTransactionId(Long transactionId);

    List<FraudAlert> findByUserId(String userId);

    List<FraudAlert> findByStatus(String status);

    long countByStatus(String status);

    boolean existsByTransactionId(Long transactionId);
}
