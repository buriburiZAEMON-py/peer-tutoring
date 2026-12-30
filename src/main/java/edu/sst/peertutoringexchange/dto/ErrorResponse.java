package edu.sst.peertutoringexchange.dto;

import java.util.Map;

/**
 * Body of every error response. {@code errors} maps field or parameter names to messages,
 * and is an empty object for errors that are not about a specific field.
 */
public record ErrorResponse(
        int status,
        String message,
        String path,
        Map<String, String> errors
) {
}
