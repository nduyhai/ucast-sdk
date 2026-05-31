package com.nduyhai.sql;

import java.util.List;
import java.util.Objects;

public record SqlPredicate(String sql, List<Object> parameters) {
    public SqlPredicate {
        Objects.requireNonNull(sql, "sql");
        parameters = List.copyOf(Objects.requireNonNull(parameters, "parameters"));
    }
}
