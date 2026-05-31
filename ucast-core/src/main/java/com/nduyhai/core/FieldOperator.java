package com.nduyhai.core;

public enum FieldOperator {
    EQ("eq"),
    NE("ne"),
    LT("lt"),
    LTE("lte"),
    GT("gt"),
    GTE("gte"),
    IN("in"),
    NIN("nin"),
    CONTAINS("contains"),
    STARTS_WITH("startswith"),
    ENDS_WITH("endswith");

    private final String value;

    FieldOperator(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public static FieldOperator from(String value) {
        for (FieldOperator operator : values()) {
            if (operator.value.equals(value)) {
                return operator;
            }
        }
        throw new IllegalArgumentException("Unsupported field operator: " + value);
    }
}
