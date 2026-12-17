package com.geopolitical_dude.be_service.ingestion;

public class ExportFeedException extends RuntimeException {

	public ExportFeedException(String message) {
		super(message);
	}

	public ExportFeedException(String message, Throwable cause) {
		super(message, cause);
	}
}
