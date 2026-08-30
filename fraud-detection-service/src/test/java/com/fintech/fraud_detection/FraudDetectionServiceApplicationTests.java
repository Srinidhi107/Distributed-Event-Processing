package com.fintech.fraud_detection;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.test.context.EmbeddedKafka;

@SpringBootTest
@EmbeddedKafka(partitions = 1, topics = {"transaction-topic", "transaction-topic.DLT"})
class FraudDetectionServiceApplicationTests {

	@Test
	void contextLoads() {
	}

}
