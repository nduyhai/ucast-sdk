package com.nduyhai.mongodb;

import com.nduyhai.core.UcastExpression;

public interface UcastMongoRenderer {
    MongoFilter render(UcastExpression expression);
}
