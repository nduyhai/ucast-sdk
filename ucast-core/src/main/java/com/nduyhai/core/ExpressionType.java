package com.nduyhai.core;

public enum ExpressionType {
    COMPOUND("compound"),
    FIELD("field");

    private final String value;

    ExpressionType(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static ExpressionType from(String value) {
        for (ExpressionType type : values()) {
            if (type.value.equals(value)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unsupported expression type: " + value);
    }
}
