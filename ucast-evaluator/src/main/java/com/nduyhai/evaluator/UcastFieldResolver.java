package com.nduyhai.evaluator;

import java.util.Map;
import java.util.Objects;
import java.util.HashMap;

@FunctionalInterface
public interface UcastFieldResolver {
    FieldValue resolve(String field);

    static UcastFieldResolver fromMap(Map<String, ?> values) {
        Map<String, ?> valueMap = new HashMap<>(Objects.requireNonNull(values, "values"));
        return field -> valueMap.containsKey(field)
                ? FieldValue.known(valueMap.get(field))
                : FieldValue.unknown();
    }
}
