package com.example.sqsreceiver;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.cloud.aws.sqs.enabled=false")
class SqsreceiverApplicationTests {

	@Test
	void contextLoads() {
	}

}
