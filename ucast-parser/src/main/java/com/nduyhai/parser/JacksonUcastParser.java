package com.nduyhai.parser;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nduyhai.core.CompoundExpression;
import com.nduyhai.core.CompoundOperator;
import com.nduyhai.core.ExpressionType;
import com.nduyhai.core.FieldExpression;
import com.nduyhai.core.FieldOperator;
import com.nduyhai.core.UcastArray;
import com.nduyhai.core.UcastExpression;
import com.nduyhai.core.UcastScalar;
import com.nduyhai.core.UcastValue;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class JacksonUcastParser implements UcastParser {
    private final ObjectMapper objectMapper;

    public JacksonUcastParser() {
        this(new ObjectMapper());
    }

    public JacksonUcastParser(ObjectMapper objectMapper) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
    }

    @Override
    public UcastExpression parse(String source) {
        try {
            return parseExpression(objectMapper.readTree(source));
        } catch (IOException e) {
            throw new UcastParseException("Invalid UCAST JSON", e);
        }
    }

    private UcastExpression parseExpression(JsonNode node) {
        requireObject(node, "expression");
        JsonNode typeNode = require(node, "type");
        ExpressionType type = ExpressionType.from(requireText(typeNode, "type"));
        return switch (type) {
            case COMPOUND -> parseCompound(node);
            case FIELD -> parseField(node);
        };
    }

    private CompoundExpression parseCompound(JsonNode node) {
        CompoundOperator operator = CompoundOperator.from(requireText(require(node, "operator"), "operator"));
        JsonNode valueNode = require(node, "value");
        if (!valueNode.isArray()) {
            throw new UcastParseException("compound.value must be an array");
        }
        List<UcastExpression> expressions = new ArrayList<>();
        for (JsonNode item : valueNode) {
            expressions.add(parseExpression(item));
        }
        return new CompoundExpression(operator, expressions);
    }

    private FieldExpression parseField(JsonNode node) {
        String field = requireText(require(node, "field"), "field");
        FieldOperator operator = FieldOperator.from(requireText(require(node, "operator"), "operator"));
        return new FieldExpression(field, operator, parseValue(require(node, "value")));
    }

    private UcastValue parseValue(JsonNode node) {
        if (node.isArray()) {
            List<UcastValue> values = new ArrayList<>();
            for (JsonNode item : node) {
                values.add(parseValue(item));
            }
            return new UcastArray(values);
        }
        if (node.isTextual()) {
            return new UcastScalar(node.textValue());
        }
        if (node.isNumber()) {
            return new UcastScalar(node.decimalValue());
        }
        if (node.isBoolean()) {
            return new UcastScalar(node.booleanValue());
        }
        if (node.isNull()) {
            return new UcastScalar(null);
        }
        throw new UcastParseException("field.value must be a scalar or an array");
    }

    private JsonNode require(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isMissingNode()) {
            throw new UcastParseException("Missing required field: " + field);
        }
        return value;
    }

    private void requireObject(JsonNode node, String name) {
        if (node == null || !node.isObject()) {
            throw new UcastParseException(name + " must be an object");
        }
    }

    private String requireText(JsonNode node, String name) {
        if (!node.isTextual()) {
            throw new UcastParseException(name + " must be a string");
        }
        return node.textValue();
    }
}
