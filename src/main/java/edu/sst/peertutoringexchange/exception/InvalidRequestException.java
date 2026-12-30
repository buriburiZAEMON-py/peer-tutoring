package edu.sst.peertutoringexchange.exception;

import java.util.Map;

/** The service detected invalid data or values (HTTP 400). {@code errors} maps field names to messages. */
public class InvalidRequestException extends RuntimeException {

    private final Map<String, String> errors;

    public InvalidRequestException(String message) {
        this(message, Map.of());
    }

    public InvalidRequestException(String message, Map<String, String> errors) {
        super(message);
        this.errors = Map.copyOf(errors);
    }

    public Map<String, String> getErrors() {
        return errors;
    }
}
