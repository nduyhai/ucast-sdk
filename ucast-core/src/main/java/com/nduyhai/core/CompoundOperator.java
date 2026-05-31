package com.nduyhai.core;

public enum CompoundOperator {
    AND("and"),
    OR("or"),
    NOT("not");

    private final String value;

    CompoundOperator(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static CompoundOperator from(String value) {
        for (CompoundOperator operator : values()) {
            if (operator.value.equals(value)) {
                return operator;
            }
        }
        throw new IllegalArgumentException("Unsupported compound operator: " + value);
    }
}
