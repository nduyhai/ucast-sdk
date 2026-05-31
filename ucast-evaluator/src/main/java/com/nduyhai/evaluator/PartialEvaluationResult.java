package com.nduyhai.evaluator;

import com.nduyhai.core.UcastExpression;

import java.util.Objects;
import java.util.Optional;

public final class PartialEvaluationResult {
    private static final PartialEvaluationResult TRUE = new PartialEvaluationResult(Boolean.TRUE, null);
    private static final PartialEvaluationResult FALSE = new PartialEvaluationResult(Boolean.FALSE, null);

    private final Boolean value;
    private final UcastExpression residual;

    private PartialEvaluationResult(Boolean value, UcastExpression residual) {
        this.value = value;
        this.residual = residual;
    }

    public static PartialEvaluationResult trueResult() {
        return TRUE;
    }

    public static PartialEvaluationResult falseResult() {
        return FALSE;
    }

    public static PartialEvaluationResult unknown(UcastExpression residual) {
        return new PartialEvaluationResult(null, Objects.requireNonNull(residual, "residual"));
    }

    public boolean resolved() {
        return value != null;
    }

    public Optional<Boolean> value() {
        return Optional.ofNullable(value);
    }

    public Optional<UcastExpression> residual() {
        return Optional.ofNullable(residual);
    }
}
