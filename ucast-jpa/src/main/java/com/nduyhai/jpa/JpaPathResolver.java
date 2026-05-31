package com.nduyhai.jpa;

import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Root;

import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

@FunctionalInterface
public interface JpaPathResolver {
    Path<?> resolve(Root<?> root, String field);

    static JpaPathResolver strictPath() {
        Pattern pattern = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*(\\.[A-Za-z_][A-Za-z0-9_]*)*");
        return (root, field) -> {
            Objects.requireNonNull(root, "root");
            Objects.requireNonNull(field, "field");
            if (!pattern.matcher(field).matches()) {
                throw new JpaRenderException("Unsafe JPA field path: " + field);
            }
            return resolveDotPath(root, field);
        };
    }

    static JpaPathResolver fromMap(Map<String, String> fields) {
        Map<String, String> fieldMap = Map.copyOf(Objects.requireNonNull(fields, "fields"));
        return (root, field) -> {
            String resolved = fieldMap.get(field);
            if (resolved == null) {
                throw new JpaRenderException("Unknown JPA field: " + field);
            }
            return resolveDotPath(root, resolved);
        };
    }

    private static Path<?> resolveDotPath(Path<?> root, String path) {
        Path<?> current = root;
        for (String segment : path.split("\\.")) {
            current = current.get(segment);
        }
        return current;
    }
}
