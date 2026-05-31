package com.nduyhai.core;

import java.util.List;
import java.util.Objects;

public record CompoundExpression(CompoundOperator operator, List<UcastExpression> value) implements UcastExpression {
    public CompoundExpression {
        Objects.requireNonNull(operator, "operator");
        value = List.copyOf(Objects.requireNonNull(value, "value"));
    }

    @Override
    public ExpressionType type() {
        return ExpressionType.COMPOUND;
    }
}
