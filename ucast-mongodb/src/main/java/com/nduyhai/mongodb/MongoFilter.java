package com.nduyhai.mongodb;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public record MongoFilter(Map<String, Object> document) {
    public MongoFilter {
        document = new LinkedHashMap<>(Objects.requireNonNull(document, "document"));
    }
}
