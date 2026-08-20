package com.example.sqsreceiver;

import io.awspring.cloud.sqs.annotation.SqsListener;

import java.util.Map.Entry;
import java.util.Iterator;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import software.amazon.awssdk.services.sqs.model.Message;
import software.amazon.awssdk.services.sqs.model.MessageAttributeValue;
import tools.jackson.core.JacksonException;

@Component
public class SqsMessageConsumer {

	private static final Logger logger = LoggerFactory.getLogger(SqsMessageConsumer.class);
	private final RestClient afterReceiveClient;

	public SqsMessageConsumer(@Value("${after-receive.base-url}") String afterReceiveBaseUrl) {
		this.afterReceiveClient = RestClient.builder().baseUrl(afterReceiveBaseUrl).build();
	}

	@SqsListener("${app.sqs.queue-url}")
	public void consume(Message originalMessage) throws JacksonException {
		logger.info("body: {}", originalMessage.body());
		logger.info("attributesAsStrings: {}", originalMessage.attributesAsStrings());

		Set<Entry<String, MessageAttributeValue>> sets = originalMessage.messageAttributes().entrySet();
		Iterator<Entry<String, MessageAttributeValue>> it = sets.iterator();
		while (it.hasNext()) {
			Entry<String, MessageAttributeValue> item = it.next();
			logger.info("Attribute Key = {}, value = {}", item.getKey(), item.getValue().stringValue());
		}

		afterReceiveClient.post()
				.uri("/after-receive")
				.retrieve()
				.toBodilessEntity();
		logger.info("After-receive endpoint called successfully");
	}
}
