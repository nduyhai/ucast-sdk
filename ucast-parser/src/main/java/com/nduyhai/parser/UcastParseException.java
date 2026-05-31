package com.nduyhai.parser;

public class UcastParseException extends RuntimeException {
    public UcastParseException(String message) {
        super(message);
    }

    public UcastParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
