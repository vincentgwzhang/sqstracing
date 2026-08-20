package com.example.afterreceivesqs;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/after-receive")
public class AfterReceiveController {

	private static final Logger logger = LoggerFactory.getLogger(AfterReceiveController.class);

	@PostMapping
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void afterReceive() {
		logger.info("Received callback after SQS message processing");
	}
}
