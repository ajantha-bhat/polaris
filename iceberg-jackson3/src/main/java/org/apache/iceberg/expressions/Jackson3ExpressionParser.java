/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.iceberg.expressions;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import org.apache.iceberg.Jackson3SingleValueParser;
import org.apache.iceberg.Schema;
import org.apache.iceberg.relocated.com.google.common.base.Preconditions;
import org.apache.iceberg.relocated.com.google.common.collect.ImmutableList;
import org.apache.iceberg.relocated.com.google.common.collect.Iterables;
import org.apache.iceberg.transforms.Transforms;
import org.apache.iceberg.types.Types;
import org.apache.polaris.iceberg.jackson3.IcebergJson;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;

// Adapted from org.apache.iceberg.expressions.ExpressionParser for Jackson 3.
public class Jackson3ExpressionParser {

  private static final String TYPE = "type";
  private static final String VALUE = "value";
  private static final String VALUES = "values";
  private static final String TRANSFORM = "transform";
  private static final String TERM = "term";
  private static final String LEFT = "left";
  private static final String RIGHT = "right";
  private static final String CHILD = "child";
  private static final String REFERENCE = "reference";
  private static final String LITERAL = "literal";

  private Jackson3ExpressionParser() {}

  public static void toJson(Expression expression, JsonGenerator gen) {
    ExpressionVisitors.visit(expression, new JsonGeneratorVisitor(gen));
  }

  private static class JsonGeneratorVisitor
      extends ExpressionVisitors.CustomOrderExpressionVisitor<Void> {
    private final JsonGenerator gen;

    private JsonGeneratorVisitor(JsonGenerator gen) {
      this.gen = gen;
    }

    /**
     * A convenience method to make code more readable by calling {@code toJson} instead of {@code
     * get()}
     */
    private void toJson(Supplier<Void> child) {
      child.get();
    }

    @FunctionalInterface
    private interface Task {
      void run() throws IOException;
    }

    private Void generate(Task task) {
      try {
        task.run();
      } catch (IOException e) {
        throw new UncheckedIOException(e);
      }

      return null;
    }

    @Override
    public Void alwaysTrue() {
      return generate(() -> gen.writeBoolean(true));
    }

    @Override
    public Void alwaysFalse() {
      return generate(() -> gen.writeBoolean(false));
    }

    @Override
    public Void not(Supplier<Void> child) {
      return generate(() -> {
        gen.writeStartObject();
        gen.writeStringProperty(TYPE, "not");
        gen.writeName(CHILD);
        toJson(child);
        gen.writeEndObject();
      });
    }

    @Override
    public Void and(Supplier<Void> left, Supplier<Void> right) {
      return generate(() -> {
        gen.writeStartObject();
        gen.writeStringProperty(TYPE, "and");
        gen.writeName(LEFT);
        toJson(left);
        gen.writeName(RIGHT);
        toJson(right);
        gen.writeEndObject();
      });
    }

    @Override
    public Void or(Supplier<Void> left, Supplier<Void> right) {
      return generate(() -> {
        gen.writeStartObject();
        gen.writeStringProperty(TYPE, "or");
        gen.writeName(LEFT);
        toJson(left);
        gen.writeName(RIGHT);
        toJson(right);
        gen.writeEndObject();
      });
    }

    @Override
    public <T> Void predicate(BoundPredicate<T> pred) {
      return generate(() -> {
        gen.writeStartObject();

        gen.writeStringProperty(TYPE, operationType(pred.op()));
        gen.writeName(TERM);
        term(pred.term());

        if (pred.isLiteralPredicate()) {
          gen.writeName(VALUE);
          Jackson3SingleValueParser.toJson(
              pred.term().type(), pred.asLiteralPredicate().literal().value(), gen);
        } else if (pred.isSetPredicate()) {
          gen.writeArrayPropertyStart(VALUES);
          for (T value : pred.asSetPredicate().literalSet()) {
            Jackson3SingleValueParser.toJson(pred.term().type(), value, gen);
          }
          gen.writeEndArray();
        }

        gen.writeEndObject();
      });
    }

    @Override
    public <T> Void predicate(UnboundPredicate<T> pred) {
      return generate(() -> {
        gen.writeStartObject();

        gen.writeStringProperty(TYPE, operationType(pred.op()));
        gen.writeName(TERM);
        term(pred.term());

        if (pred.literals() != null) {
          if (pred.op() == Expression.Operation.IN || pred.op() == Expression.Operation.NOT_IN) {
            gen.writeArrayPropertyStart(VALUES);
            for (Literal<T> lit : pred.literals()) {
              unboundLiteral(lit.value());
            }
            gen.writeEndArray();

          } else {
            gen.writeName(VALUE);
            unboundLiteral(pred.literal().value());
          }
        }

        gen.writeEndObject();
      });
    }

    private void unboundLiteral(Object object) throws IOException {
      // this handles each type supported in Literals.from
      if (object instanceof Integer) {
        Jackson3SingleValueParser.toJson(Types.IntegerType.get(), object, gen);
      } else if (object instanceof Long) {
        Jackson3SingleValueParser.toJson(Types.LongType.get(), object, gen);
      } else if (object instanceof String) {
        Jackson3SingleValueParser.toJson(Types.StringType.get(), object, gen);
      } else if (object instanceof Float) {
        Jackson3SingleValueParser.toJson(Types.FloatType.get(), object, gen);
      } else if (object instanceof Double) {
        Jackson3SingleValueParser.toJson(Types.DoubleType.get(), object, gen);
      } else if (object instanceof Boolean) {
        Jackson3SingleValueParser.toJson(Types.BooleanType.get(), object, gen);
      } else if (object instanceof ByteBuffer) {
        Jackson3SingleValueParser.toJson(Types.BinaryType.get(), object, gen);
      } else if (object instanceof byte[] array) {
        Jackson3SingleValueParser.toJson(Types.BinaryType.get(), ByteBuffer.wrap(array), gen);
      } else if (object instanceof UUID) {
        Jackson3SingleValueParser.toJson(Types.UUIDType.get(), object, gen);
      } else if (object instanceof BigDecimal decimal) {
        Jackson3SingleValueParser.toJson(
            Types.DecimalType.of(decimal.precision(), decimal.scale()), decimal, gen);
      }
    }

    private String operationType(Expression.Operation op) {
      return op.toString().replace('_', '-').toLowerCase(Locale.ROOT);
    }

    private void term(Term term) throws IOException {
      if (term instanceof UnboundTransform<?, ?> transform) {
        transform(transform.transform().toString(), transform.ref().name());
        return;
      } else if (term instanceof BoundTransform<?, ?> transform) {
        transform(transform.transform().toString(), transform.ref().name());
        return;
      } else if (term instanceof Reference<?> reference) {
        gen.writeString(reference.name());
        return;
      }

      throw new UnsupportedOperationException("Cannot write unsupported term: " + term);
    }

    private void transform(String transform, String name) throws IOException {
      gen.writeStartObject();
      gen.writeStringProperty(TYPE, TRANSFORM);
      gen.writeStringProperty(TRANSFORM, transform);
      gen.writeStringProperty(TERM, name);
      gen.writeEndObject();
    }
  }

  public static Expression fromJson(JsonNode json) {
    return fromJson(json, null);
  }

  static Expression fromJson(JsonNode json, Schema schema) {
    Preconditions.checkArgument(null != json, "Cannot parse expression from null object");
    // check for constant expressions
    if (json.isBoolean()) {
      if (json.asBoolean()) {
        return Expressions.alwaysTrue();
      } else {
        return Expressions.alwaysFalse();
      }
    }

    Preconditions.checkArgument(
        json.isObject(), "Cannot parse expression from non-object: %s", json);

    String type = IcebergJson.getString(TYPE, json);
    if (type.equalsIgnoreCase(LITERAL)) {
      if (IcebergJson.getBool(VALUE, json)) {
        return Expressions.alwaysTrue();
      } else {
        return Expressions.alwaysFalse();
      }
    }

    Expression.Operation op = fromType(type);
    switch (op) {
      case NOT:
        return Expressions.not(fromJson(IcebergJson.get(CHILD, json), schema));
      case AND:
        return Expressions.and(
            fromJson(IcebergJson.get(LEFT, json), schema),
            fromJson(IcebergJson.get(RIGHT, json), schema));
      case OR:
        return Expressions.or(
            fromJson(IcebergJson.get(LEFT, json), schema),
            fromJson(IcebergJson.get(RIGHT, json), schema));
      default:
        break;
    }

    return predicateFromJson(op, json, schema);
  }

  private static Expression.Operation fromType(String type) {
    return Expression.Operation.fromString(type.replace('-', '_'));
  }

  @SuppressWarnings("unchecked")
  private static <T> UnboundPredicate<T> predicateFromJson(
      Expression.Operation op, JsonNode node, Schema schema) {
    UnboundTerm<T> term = term(IcebergJson.get(TERM, node));

    Function<JsonNode, T> convertValue;
    if (schema != null) {
      BoundTerm<?> bound = term.bind(schema.asStruct(), false);
      convertValue = valueNode -> (T) Jackson3SingleValueParser.fromJson(bound.type(), valueNode);
    } else {
      convertValue = valueNode -> (T) Jackson3ExpressionParser.asObject(valueNode);
    }

    switch (op) {
      case IS_NULL:
      case NOT_NULL:
      case IS_NAN:
      case NOT_NAN:
        // unary predicates
        Preconditions.checkArgument(
            !node.has(VALUE), "Cannot parse %s predicate: has invalid value field", op);
        Preconditions.checkArgument(
            !node.has(VALUES), "Cannot parse %s predicate: has invalid values field", op);
        return Expressions.predicate(op, term);
      case LT:
      case LT_EQ:
      case GT:
      case GT_EQ:
      case EQ:
      case NOT_EQ:
      case STARTS_WITH:
      case NOT_STARTS_WITH:
        // literal predicates
        Preconditions.checkArgument(
            node.has(VALUE), "Cannot parse %s predicate: missing value", op);
        Preconditions.checkArgument(
            !node.has(VALUES), "Cannot parse %s predicate: has invalid values field", op);
        T value = literal(IcebergJson.get(VALUE, node), convertValue);
        return Expressions.predicate(op, term, ImmutableList.of(value));
      case IN:
      case NOT_IN:
        // literal set predicates
        Preconditions.checkArgument(
            node.has(VALUES), "Cannot parse %s predicate: missing values", op);
        Preconditions.checkArgument(
            !node.has(VALUE), "Cannot parse %s predicate: has invalid value field", op);
        JsonNode valuesNode = IcebergJson.get(VALUES, node);
        Preconditions.checkArgument(
            valuesNode.isArray(), "Cannot parse literals from non-array: %s", valuesNode);
        return Expressions.predicate(
            op,
            term,
            Iterables.transform(
                ((ArrayNode) valuesNode)::iterator, valueNode -> literal(valueNode, convertValue)));
      default:
        throw new UnsupportedOperationException("Unsupported operation: " + op);
    }
  }

  private static <T> T literal(JsonNode valueNode, Function<JsonNode, T> toValue) {
    if (valueNode.isObject() && valueNode.has(TYPE)) {
      String type = IcebergJson.getString(TYPE, valueNode);
      Preconditions.checkArgument(
          type.equalsIgnoreCase(LITERAL), "Cannot parse type as a literal: %s", type);
      return toValue.apply(IcebergJson.get(VALUE, valueNode));
    }

    // the node is a directly embedded literal value
    return toValue.apply(valueNode);
  }

  private static Object asObject(JsonNode node) {
    if (node.isIntegralNumber() && node.canConvertToLong()) {
      return node.asLong();
    } else if (node.isString()) {
      return node.asString();
    } else if (node.isFloatingPointNumber()) {
      return node.asDouble();
    } else if (node.isBoolean()) {
      return node.asBoolean();
    } else {
      throw new IllegalArgumentException("Cannot convert JSON to literal: " + node);
    }
  }

  @SuppressWarnings("unchecked")
  private static <T> UnboundTerm<T> term(JsonNode node) {
    if (node.isString()) {
      return Expressions.ref(node.asString());
    } else if (node.isObject()) {
      String type = IcebergJson.getString(TYPE, node);
      switch (type) {
        case REFERENCE:
          return Expressions.ref(IcebergJson.getString(TERM, node));
        case TRANSFORM:
          UnboundTerm<T> child = term(IcebergJson.get(TERM, node));
          String transform = IcebergJson.getString(TRANSFORM, node);
          return (UnboundTerm<T>)
              Expressions.transform(child.ref().name(), Transforms.fromString(transform));
        default:
          throw new IllegalArgumentException("Cannot parse type as a reference: " + type);
      }
    }

    throw new IllegalArgumentException(
        "Cannot parse reference (requires string or object): " + node);
  }
}
