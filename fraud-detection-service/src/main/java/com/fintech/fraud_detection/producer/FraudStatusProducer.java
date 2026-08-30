package com.fintech.fraud_detection.producer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import com.fintech.fraud_detection.event.FraudEvaluatedEvent;

@Service
public class FraudStatusProducer {

    private static final Logger logger = LoggerFactory.getLogger(FraudStatusProducer.class);
    private static final String FRAUD_STATUS_TOPIC = "fraud-status-topic";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public FraudStatusProducer(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishStatusEvent(FraudEvaluatedEvent event) {
        logger.info("Publishing FraudEvaluatedEvent to topic '{}': transactionId={}, status={}",
                FRAUD_STATUS_TOPIC, event.getTransactionId(), event.getStatus());

        kafkaTemplate.send(FRAUD_STATUS_TOPIC, String.valueOf(event.getTransactionId()), event);
    }
}
