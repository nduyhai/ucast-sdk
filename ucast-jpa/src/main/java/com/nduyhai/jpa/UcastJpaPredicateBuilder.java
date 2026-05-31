package com.nduyhai.jpa;

import com.nduyhai.core.UcastExpression;
import jakarta.persistence.criteria.Predicate;

public interface UcastJpaPredicateBuilder {
    Predicate build(UcastExpression expression, JpaCriteriaContext<?> context);
}
