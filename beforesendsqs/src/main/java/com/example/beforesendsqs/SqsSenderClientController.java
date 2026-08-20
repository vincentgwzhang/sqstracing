package com.example.beforesendsqs;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

@RestController
@RequestMapping("/trigger")
public class SqsSenderClientController {

	private final RestClient sqsSenderClient;

	public SqsSenderClientController(@Value("${sqssender.base-url}") String sqsSenderBaseUrl) {
		this.sqsSenderClient = RestClient.builder().baseUrl(sqsSenderBaseUrl).build();
	}

	@PostMapping
	@ResponseStatus(HttpStatus.ACCEPTED)
	public void trigger() {
		sqsSenderClient.post()
				.uri("/messages")
				.retrieve()
				.toBodilessEntity();
	}
}
