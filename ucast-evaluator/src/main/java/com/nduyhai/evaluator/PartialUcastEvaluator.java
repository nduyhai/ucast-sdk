package com.nduyhai.evaluator;

import com.nduyhai.core.UcastExpression;

public interface PartialUcastEvaluator {
    PartialEvaluationResult evaluate(UcastExpression expression, UcastFieldResolver fieldResolver);
}
