package com.discpedia.exception;

import org.springframework.http.HttpStatusCode;

public class SpotifyApiException extends RuntimeException {

	private final HttpStatusCode statusCode;

	public SpotifyApiException(HttpStatusCode statusCode, String message) {
		super(message);
		this.statusCode = statusCode;
	}

	public SpotifyApiException(HttpStatusCode statusCode, String message, Throwable cause) {
		super(message, cause);
		this.statusCode = statusCode;
	}

	public HttpStatusCode getStatusCode() {
		return statusCode;
	}
}
