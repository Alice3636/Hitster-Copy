package com.hitster.client.utils;

import com.google.gson.Gson;
import com.hitster.dto.ErrorResponseDTO;

/* Reads a clear error message from server responses. */
public final class ErrorResponseParser {

    private static final Gson GSON = new Gson();

    /* Keeps this helper class from being created. */
    private ErrorResponseParser() {
    }

    /* Returns the server error text or a fallback message. */
    public static String getErrorMessage(String responseBody, String fallbackMessage) {
        if (responseBody == null || responseBody.trim().isEmpty()) {
            return fallbackMessage;
        }

        try {
            ErrorResponseDTO errorResponse = GSON.fromJson(responseBody, ErrorResponseDTO.class);
            if (errorResponse != null &&
                    errorResponse.errorMessage() != null &&
                    !errorResponse.errorMessage().trim().isEmpty()) {
                return errorResponse.errorMessage();
            }
        } catch (Exception ignored) {

        }

        return responseBody;
    }
}
