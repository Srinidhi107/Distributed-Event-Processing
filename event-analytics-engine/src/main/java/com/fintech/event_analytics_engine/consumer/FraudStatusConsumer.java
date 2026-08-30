package com.fintech.event_analytics_engine.consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import com.fintech.event_analytics_engine.event.FraudEvaluatedEvent;
import com.fintech.event_analytics_engine.service.TransactionService;

@Service
public class FraudStatusConsumer {

    private static final Logger logger = LoggerFactory.getLogger(FraudStatusConsumer.class);

    private final TransactionService transactionService;

    public FraudStatusConsumer(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @KafkaListener(topics = "fraud-status-topic", groupId = "transaction-status-group")
    public void consumeStatusEvent(FraudEvaluatedEvent event) {
        logger.info("Received FraudEvaluatedEvent from Kafka: transactionId={}, status={}, reason={}",
                event.getTransactionId(), event.getStatus(), event.getReason());

        try {
            transactionService.updateTransactionStatus(event.getTransactionId(), event.getStatus());
        } catch (Exception e) {
            logger.error("Failed to update transaction status for transaction id {}: {}",
                    event.getTransactionId(), e.getMessage(), e);
        }
    }
}
