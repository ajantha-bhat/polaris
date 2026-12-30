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
package org.apache.polaris.iceberg.jackson3;

import java.io.IOException;
import java.util.List;
import org.apache.iceberg.expressions.Expression;
import org.apache.iceberg.expressions.Jackson3ExpressionParser;
import org.apache.iceberg.relocated.com.google.common.base.Preconditions;
import org.apache.iceberg.rest.requests.PlanTableScanRequest;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JsonNode;

// Adapted from org.apache.iceberg.rest.requests.PlanTableScanRequestParser for Jackson 3.
final class PlanTableScanRequestParser {
  private static final String SNAPSHOT_ID = "snapshot-id";
  private static final String SELECT = "select";
  private static final String FILTER = "filter";
  private static final String CASE_SENSITIVE = "case-sensitive";
  private static final String USE_SNAPSHOT_SCHEMA = "use-snapshot-schema";
  private static final String START_SNAPSHOT_ID = "start-snapshot-id";
  private static final String END_SNAPSHOT_ID = "end-snapshot-id";
  private static final String STATS_FIELDS = "stats-fields";
  private static final String MIN_ROWS_REQUESTED = "min-rows-requested";

  private PlanTableScanRequestParser() {}

  @SuppressWarnings("checkstyle:CyclomaticComplexity")
  public static void toJson(PlanTableScanRequest request, JsonGenerator gen) throws IOException {
    Preconditions.checkArgument(null != request, "Invalid planTableScanRequest: null");

    if (request.snapshotId() != null
        || request.startSnapshotId() != null
        || request.endSnapshotId() != null) {
      Preconditions.checkArgument(
          request.snapshotId() != null
              ^ (request.startSnapshotId() != null && request.endSnapshotId() != null),
          "Either snapshotId must be provided or both startSnapshotId and endSnapshotId must be provided");
    }

    gen.writeStartObject();
    if (request.snapshotId() != null) {
      gen.writeNumberProperty(SNAPSHOT_ID, request.snapshotId());
    }

    if (request.startSnapshotId() != null) {
      gen.writeNumberProperty(START_SNAPSHOT_ID, request.startSnapshotId());
    }

    if (request.endSnapshotId() != null) {
      gen.writeNumberProperty(END_SNAPSHOT_ID, request.endSnapshotId());
    }

    if (request.select() != null && !request.select().isEmpty()) {
      IcebergJson.writeStringArray(SELECT, request.select(), gen);
    }

    if (request.filter() != null) {
      gen.writeName(FILTER);
      Jackson3ExpressionParser.toJson(request.filter(), gen);
    }

    gen.writeBooleanProperty(CASE_SENSITIVE, request.caseSensitive());
    gen.writeBooleanProperty(USE_SNAPSHOT_SCHEMA, request.useSnapshotSchema());

    if (request.statsFields() != null && !request.statsFields().isEmpty()) {
      IcebergJson.writeStringArray(STATS_FIELDS, request.statsFields(), gen);
    }

    if (null != request.minRowsRequested()) {
      gen.writeNumberProperty(MIN_ROWS_REQUESTED, request.minRowsRequested());
    }

    gen.writeEndObject();
  }

  public static PlanTableScanRequest fromJson(JsonNode json) {
    Preconditions.checkArgument(null != json, "Invalid planTableScanRequest: null");

    Long snapshotId = IcebergJson.getLongOrNull(SNAPSHOT_ID, json);
    Long startSnapshotId = IcebergJson.getLongOrNull(START_SNAPSHOT_ID, json);
    Long endSnapshotId = IcebergJson.getLongOrNull(END_SNAPSHOT_ID, json);
    Long minRowsRequested = IcebergJson.getLongOrNull(MIN_ROWS_REQUESTED, json);
    List<String> select = IcebergJson.getStringListOrNull(SELECT, json);

    Expression filter = null;
    // Unlike the optional fields above, an explicit null filter is intentionally rejected to stay
    // aligned with the OpenAPI spec, where filter is a non-nullable expression: has() + fromJson
    // throws rather than treating null as "no filter" and silently widening the scan.
    if (json.has(FILTER)) {
      filter = Jackson3ExpressionParser.fromJson(json.get(FILTER));
    }

    boolean caseSensitive = true;
    if (json.hasNonNull(CASE_SENSITIVE)) {
      caseSensitive = IcebergJson.getBool(CASE_SENSITIVE, json);
    }

    boolean useSnapshotSchema = false;
    if (json.hasNonNull(USE_SNAPSHOT_SCHEMA)) {
      useSnapshotSchema = IcebergJson.getBool(USE_SNAPSHOT_SCHEMA, json);
    }

    List<String> statsFields = IcebergJson.getStringListOrNull(STATS_FIELDS, json);

    return PlanTableScanRequest.builder()
        .withSnapshotId(snapshotId)
        .withSelect(select)
        .withFilter(filter)
        .withCaseSensitive(caseSensitive)
        .withUseSnapshotSchema(useSnapshotSchema)
        .withStartSnapshotId(startSnapshotId)
        .withEndSnapshotId(endSnapshotId)
        .withStatsFields(statsFields)
        .withMinRowsRequested(minRowsRequested)
        .build();
  }
}
