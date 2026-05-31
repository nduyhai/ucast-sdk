package com.nduyhai.sql;

import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

@FunctionalInterface
public interface SqlFieldResolver {
    String resolve(String field);

    static SqlFieldResolver strictIdentifier() {
        Pattern pattern = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*(\\.[A-Za-z_][A-Za-z0-9_]*)*");
        return field -> {
            Objects.requireNonNull(field, "field");
            if (!pattern.matcher(field).matches()) {
                throw new SqlRenderException("Unsafe SQL field name: " + field);
            }
            return field;
        };
    }

    static SqlFieldResolver fromMap(Map<String, String> fields) {
        Map<String, String> fieldMap = Map.copyOf(Objects.requireNonNull(fields, "fields"));
        return field -> {
            String resolved = fieldMap.get(field);
            if (resolved == null) {
                throw new SqlRenderException("Unknown SQL field: " + field);
            }
            return resolved;
        };
    }
}
