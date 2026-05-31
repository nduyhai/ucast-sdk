package com.nduyhai.validator;

import java.util.Objects;

public record ValidationViolation(String path, String message) {
    public ValidationViolation {
        Objects.requireNonNull(path, "path");
        Objects.requireNonNull(message, "message");
    }
}
