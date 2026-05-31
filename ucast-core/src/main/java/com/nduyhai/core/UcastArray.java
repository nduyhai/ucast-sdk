package com.nduyhai.core;

import java.util.List;
import java.util.Objects;

public record UcastArray(List<UcastValue> values) implements UcastValue {
    public UcastArray {
        values = List.copyOf(Objects.requireNonNull(values, "values"));
    }
}
