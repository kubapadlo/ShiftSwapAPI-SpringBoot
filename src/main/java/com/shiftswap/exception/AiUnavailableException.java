package com.shiftswap.exception;

public class AiUnavailableException extends RuntimeException {

    public AiUnavailableException(Throwable cause) {
        super("AI service is unavailable, please try again later", cause);
    }
}
