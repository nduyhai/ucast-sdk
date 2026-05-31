package com.nduyhai.sql;

import com.nduyhai.core.UcastExpression;

public interface UcastSqlRenderer {
    SqlPredicate render(UcastExpression expression);
}
