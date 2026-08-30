package com.fintech.event_analytics_engine;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.test.context.EmbeddedKafka;

@SpringBootTest
@EmbeddedKafka(partitions = 1, topics = {"transaction-topic", "fraud-status-topic"})
class EventAnalyticsEngineApplicationTests {

	@Test
	void contextLoads() {
	}

}
