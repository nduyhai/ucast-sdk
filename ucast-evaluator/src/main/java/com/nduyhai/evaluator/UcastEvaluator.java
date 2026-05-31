package com.nduyhai.evaluator;

import com.nduyhai.core.UcastExpression;

public interface UcastEvaluator<C, R> {
    R evaluate(UcastExpression expression, C context);
}
