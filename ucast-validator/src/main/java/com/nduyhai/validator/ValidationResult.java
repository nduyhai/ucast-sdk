package com.nduyhai.validator;

import java.util.List;
import java.util.Objects;

public record ValidationResult(List<ValidationViolation> violations) {
    public ValidationResult {
        violations = List.copyOf(Objects.requireNonNull(violations, "violations"));
    }

    public boolean valid() {
        return violations.isEmpty();
    }

    public static ValidationResult validResult() {
        return new ValidationResult(List.of());
    }
}
