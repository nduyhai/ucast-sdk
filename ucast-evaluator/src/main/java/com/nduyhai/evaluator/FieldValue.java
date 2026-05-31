package com.nduyhai.evaluator;

public record FieldValue(boolean known, Object value) {
    public static FieldValue known(Object value) {
        return new FieldValue(true, value);
    }

    public static FieldValue unknown() {
        return new FieldValue(false, null);
    }
}
