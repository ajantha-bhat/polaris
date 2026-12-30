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
package org.apache.iceberg.metrics;

import java.io.IOException;
import java.util.List;
import org.apache.iceberg.expressions.Expression;
import org.apache.iceberg.expressions.Jackson3ExpressionParser;
import org.apache.iceberg.relocated.com.google.common.base.Preconditions;
import org.apache.polaris.iceberg.jackson3.IcebergJson;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JsonNode;

// Adapted from org.apache.iceberg.metrics.ScanReportParser for Jackson 3.
public class Jackson3ScanReportParser {
  private static final String TABLE_NAME = "table-name";
  private static final String SNAPSHOT_ID = "snapshot-id";
  private static final String FILTER = "filter";
  private static final String SCHEMA_ID = "schema-id";
  private static final String PROJECTED_FIELD_IDS = "projected-field-ids";
  private static final String PROJECTED_FIELD_NAMES = "projected-field-names";
  private static final String METRICS = "metrics";
  private static final String METADATA = "metadata";

  private Jackson3ScanReportParser() {}

  public static void toJson(ScanReport scanReport, JsonGenerator gen) throws IOException {
    Preconditions.checkArgument(null != scanReport, "Invalid scan report: null");

    gen.writeStartObject();
    toJsonWithoutStartEnd(scanReport, gen);
    gen.writeEndObject();
  }

  /**
   * This serializes the {@link ScanReport} without writing a start/end object and is mainly used by
   * {@code ReportMetricsRequest}.
   *
   * @param scanReport The {@link ScanReport} to serialize
   * @param gen The {@link JsonGenerator} to use
   * @throws IOException If an error occurs while serializing
   */
  public static void toJsonWithoutStartEnd(ScanReport scanReport, JsonGenerator gen)
      throws IOException {
    Preconditions.checkArgument(null != scanReport, "Invalid scan report: null");

    gen.writeStringProperty(TABLE_NAME, scanReport.tableName());
    gen.writeNumberProperty(SNAPSHOT_ID, scanReport.snapshotId());

    gen.writeName(FILTER);
    Jackson3ExpressionParser.toJson(scanReport.filter(), gen);

    gen.writeNumberProperty(SCHEMA_ID, scanReport.schemaId());

    IcebergJson.writeIntegerArray(PROJECTED_FIELD_IDS, scanReport.projectedFieldIds(), gen);
    IcebergJson.writeStringArray(PROJECTED_FIELD_NAMES, scanReport.projectedFieldNames(), gen);

    gen.writeName(METRICS);
    Jackson3ScanMetricsResultParser.toJson(scanReport.scanMetrics(), gen);

    if (!scanReport.metadata().isEmpty()) {
      IcebergJson.writeStringMap(METADATA, scanReport.metadata(), gen);
    }
  }

  public static ScanReport fromJson(JsonNode json) {
    Preconditions.checkArgument(null != json, "Cannot parse scan report from null object");
    Preconditions.checkArgument(
        json.isObject(), "Cannot parse scan report from non-object: %s", json);

    String tableName = IcebergJson.getString(TABLE_NAME, json);
    long snapshotId = IcebergJson.getLong(SNAPSHOT_ID, json);
    Expression filter = Jackson3ExpressionParser.fromJson(IcebergJson.get(FILTER, json));
    int schemaId = IcebergJson.getInt(SCHEMA_ID, json);
    List<Integer> projectedFieldIds = IcebergJson.getIntegerList(PROJECTED_FIELD_IDS, json);
    List<String> projectedFieldNames = IcebergJson.getStringList(PROJECTED_FIELD_NAMES, json);
    ScanMetricsResult scanMetricsResult =
        Jackson3ScanMetricsResultParser.fromJson(IcebergJson.get(METRICS, json));
    ImmutableScanReport.Builder builder =
        ImmutableScanReport.builder()
            .tableName(tableName)
            .snapshotId(snapshotId)
            .schemaId(schemaId)
            .projectedFieldIds(projectedFieldIds)
            .projectedFieldNames(projectedFieldNames)
            .filter(filter)
            .scanMetrics(scanMetricsResult);

    if (json.has(METADATA)) {
      builder.metadata(IcebergJson.getStringMap(METADATA, json));
    }

    return builder.build();
  }
}
