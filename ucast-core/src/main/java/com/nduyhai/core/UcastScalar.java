package com.nduyhai.core;

import java.math.BigDecimal;

public record UcastScalar(Object value) implements UcastValue {
    public UcastScalar {
        if (value != null
                && !(value instanceof String)
                && !(value instanceof BigDecimal)
                && !(value instanceof Boolean)) {
            throw new IllegalArgumentException("Scalar value must be string, number, boolean, or null");
        }
    }
}
