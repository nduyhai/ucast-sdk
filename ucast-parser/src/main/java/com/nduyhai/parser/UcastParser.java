package com.nduyhai.parser;

import com.nduyhai.core.UcastExpression;

public interface UcastParser {
    UcastExpression parse(String source);
}
