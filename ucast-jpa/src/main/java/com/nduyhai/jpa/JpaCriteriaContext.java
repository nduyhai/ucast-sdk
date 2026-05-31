package com.nduyhai.jpa;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Root;

import java.util.Objects;

public record JpaCriteriaContext<T>(CriteriaBuilder criteriaBuilder, Root<T> root) {
    public JpaCriteriaContext {
        Objects.requireNonNull(criteriaBuilder, "criteriaBuilder");
        Objects.requireNonNull(root, "root");
    }
}
