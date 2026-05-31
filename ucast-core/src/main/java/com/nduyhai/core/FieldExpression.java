package com.nduyhai.core;

import java.util.Objects;

public record FieldExpression(String field, FieldOperator operator, UcastValue value) implements UcastExpression {
    public FieldExpression {
        Objects.requireNonNull(field, "field");
        Objects.requireNonNull(operator, "operator");
        Objects.requireNonNull(value, "value");
    }

    @Override
    public ExpressionType type() {
        return ExpressionType.FIELD;
    }
}
