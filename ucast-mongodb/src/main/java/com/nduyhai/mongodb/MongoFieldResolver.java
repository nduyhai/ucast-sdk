package com.nduyhai.mongodb;

import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

@FunctionalInterface
public interface MongoFieldResolver {
    String resolve(String field);

    static MongoFieldResolver strictPath() {
        Pattern pattern = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*(\\.[A-Za-z_][A-Za-z0-9_]*)*");
        return field -> {
            Objects.requireNonNull(field, "field");
            if (!pattern.matcher(field).matches()) {
                throw new MongoRenderException("Unsafe MongoDB field path: " + field);
            }
            return field;
        };
    }

    static MongoFieldResolver fromMap(Map<String, String> fields) {
        Map<String, String> fieldMap = Map.copyOf(Objects.requireNonNull(fields, "fields"));
        return field -> {
            String resolved = fieldMap.get(field);
            if (resolved == null) {
                throw new MongoRenderException("Unknown MongoDB field: " + field);
            }
            return resolved;
        };
    }
}
