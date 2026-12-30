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
import org.apache.iceberg.relocated.com.google.common.base.Preconditions;
import org.apache.polaris.iceberg.jackson3.IcebergJson;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JsonNode;

// Adapted from org.apache.iceberg.metrics.CommitReportParser for Jackson 3.
public class Jackson3CommitReportParser {
  private static final String TABLE_NAME = "table-name";
  private static final String SNAPSHOT_ID = "snapshot-id";
  private static final String SEQUENCE_NUMBER = "sequence-number";
  private static final String OPERATION = "operation";
  private static final String METRICS = "metrics";
  private static final String METADATA = "metadata";

  private Jackson3CommitReportParser() {}

  public static void toJson(CommitReport commitReport, JsonGenerator gen) throws IOException {
    Preconditions.checkArgument(null != commitReport, "Invalid commit report: null");

    gen.writeStartObject();
    toJsonWithoutStartEnd(commitReport, gen);
    gen.writeEndObject();
  }

  /**
   * This serializes the {@link CommitReport} without writing a start/end object and is mainly used
   * by {@code ReportMetricsRequest}.
   *
   * @param commitReport The {@link CommitReport} to serialize
   * @param gen The {@link JsonGenerator} to use
   * @throws IOException If an error occurs while serializing
   */
  public static void toJsonWithoutStartEnd(CommitReport commitReport, JsonGenerator gen)
      throws IOException {
    Preconditions.checkArgument(null != commitReport, "Invalid commit report: null");

    gen.writeStringProperty(TABLE_NAME, commitReport.tableName());
    gen.writeNumberProperty(SNAPSHOT_ID, commitReport.snapshotId());
    gen.writeNumberProperty(SEQUENCE_NUMBER, commitReport.sequenceNumber());
    gen.writeStringProperty(OPERATION, commitReport.operation());

    gen.writeName(METRICS);
    Jackson3CommitMetricsResultParser.toJson(commitReport.commitMetrics(), gen);

    if (!commitReport.metadata().isEmpty()) {
      IcebergJson.writeStringMap(METADATA, commitReport.metadata(), gen);
    }
  }

  public static CommitReport fromJson(JsonNode json) {
    Preconditions.checkArgument(null != json, "Cannot parse commit report from null object");
    Preconditions.checkArgument(
        json.isObject(), "Cannot parse commit report from non-object: %s", json);

    ImmutableCommitReport.Builder builder =
        ImmutableCommitReport.builder()
            .tableName(IcebergJson.getString(TABLE_NAME, json))
            .snapshotId(IcebergJson.getLong(SNAPSHOT_ID, json))
            .sequenceNumber(IcebergJson.getLong(SEQUENCE_NUMBER, json))
            .operation(IcebergJson.getString(OPERATION, json))
            .commitMetrics(
                Jackson3CommitMetricsResultParser.fromJson(IcebergJson.get(METRICS, json)));

    if (json.has(METADATA)) {
      builder.metadata(IcebergJson.getStringMap(METADATA, json));
    }

    return builder.build();
  }
}
