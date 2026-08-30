package com.fintech.event_analytics_engine.kafka;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import com.fintech.event_analytics_engine.event.TransactionCreatedEvent;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class TransactionProducerTest {

    @Mock
    private KafkaTemplate<String, TransactionCreatedEvent> kafkaTemplate;

    @InjectMocks
    private TransactionProducer producer;

    @Test
    void publishEvent_ShouldSendToTransactionTopic() {
        TransactionCreatedEvent event = new TransactionCreatedEvent(1L, "user1", 12000.0);

        producer.publishEvent(event);

        verify(kafkaTemplate, times(1)).send("transaction-topic", event);
    }
}
