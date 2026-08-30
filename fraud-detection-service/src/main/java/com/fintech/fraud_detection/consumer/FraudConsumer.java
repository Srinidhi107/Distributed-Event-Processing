package com.fintech.fraud_detection.consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.kafka.retrytopic.DltStrategy;
import org.springframework.kafka.retrytopic.TopicSuffixingStrategy;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Service;

import com.fintech.fraud_detection.event.TransactionCreatedEvent;
import com.fintech.fraud_detection.service.FraudAlertService;

@Service
public class FraudConsumer {

    private static final Logger logger = LoggerFactory.getLogger(FraudConsumer.class);

    private final FraudAlertService fraudAlertService;

    public FraudConsumer(FraudAlertService fraudAlertService) {
        this.fraudAlertService = fraudAlertService;
    }

    @RetryableTopic(
            attempts = "3",
            backoff = @Backoff(delay = 1000, multiplier = 2.0),
            topicSuffixingStrategy = TopicSuffixingStrategy.SUFFIX_WITH_INDEX_VALUE,
            dltStrategy = DltStrategy.FAIL_ON_ERROR,
            dltTopicSuffix = ".DLT",
            include = {Exception.class}
    )
    @KafkaListener(topics = "transaction-topic", groupId = "fraud-group")
    public void consume(TransactionCreatedEvent event) {
        logger.info("Processing transaction event: transactionId={}, user={}, amount={}",
                event.getId(), event.getUserId(), event.getAmount());

        try {
            fraudAlertService.evaluateAndRecord(event);
        } catch (Exception e) {
            logger.error("Error processing transaction event id {}: {}. Triggering non-blocking retry.", 
                    event.getId(), e.getMessage(), e);
            throw e;
        }
    }

    @DltHandler
    public void handleDeadLetterMessage(
            TransactionCreatedEvent event,
            @Header(value = KafkaHeaders.RECEIVED_TOPIC, required = false) String topic,
            @Header(value = KafkaHeaders.ORIGINAL_TOPIC, required = false) String originalTopic,
            @Header(value = KafkaHeaders.EXCEPTION_MESSAGE, required = false) String errorMessage) {

        logger.error("🚨 [DLT QUARANTINE] Transaction failed after all retry attempts! Routed to DLT: {}, Original Topic: {}, TransactionId: {}, User: {}, Amount: {}, Reason: {}",
                topic, originalTopic, event.getId(), event.getUserId(), event.getAmount(), errorMessage);
    }
}