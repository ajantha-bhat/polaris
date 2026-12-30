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
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JsonNode;

// Adapted from org.apache.iceberg.metrics.CommitMetricsResultParser for Jackson 3.
class Jackson3CommitMetricsResultParser {
  private Jackson3CommitMetricsResultParser() {}

  @SuppressWarnings({"checkstyle:CyclomaticComplexity", "MethodLength"})
  static void toJson(CommitMetricsResult metrics, JsonGenerator gen) throws IOException {
    Preconditions.checkArgument(null != metrics, "Invalid commit metrics: null");

    gen.writeStartObject();

    if (null != metrics.totalDuration()) {
      gen.writeName(CommitMetrics.TOTAL_DURATION);
      Jackson3TimerResultParser.toJson(metrics.totalDuration(), gen);
    }

    if (null != metrics.attempts()) {
      gen.writeName(CommitMetrics.ATTEMPTS);
      Jackson3CounterResultParser.toJson(metrics.attempts(), gen);
    }

    if (null != metrics.addedDataFiles()) {
      gen.writeName(CommitMetricsResult.ADDED_DATA_FILES);
      Jackson3CounterResultParser.toJson(metrics.addedDataFiles(), gen);
    }

    if (null != metrics.removedDataFiles()) {
      gen.writeName(CommitMetricsResult.REMOVED_DATA_FILES);
      Jackson3CounterResultParser.toJson(metrics.removedDataFiles(), gen);
    }

    if (null != metrics.totalDataFiles()) {
      gen.writeName(CommitMetricsResult.TOTAL_DATA_FILES);
      Jackson3CounterResultParser.toJson(metrics.totalDataFiles(), gen);
    }

    if (null != metrics.addedDeleteFiles()) {
      gen.writeName(CommitMetricsResult.ADDED_DELETE_FILES);
      Jackson3CounterResultParser.toJson(metrics.addedDeleteFiles(), gen);
    }

    if (null != metrics.addedEqualityDeleteFiles()) {
      gen.writeName(CommitMetricsResult.ADDED_EQ_DELETE_FILES);
      Jackson3CounterResultParser.toJson(metrics.addedEqualityDeleteFiles(), gen);
    }

    if (null != metrics.addedPositionalDeleteFiles()) {
      gen.writeName(CommitMetricsResult.ADDED_POS_DELETE_FILES);
      Jackson3CounterResultParser.toJson(metrics.addedPositionalDeleteFiles(), gen);
    }

    if (null != metrics.addedDVs()) {
      gen.writeName(CommitMetricsResult.ADDED_DVS);
      Jackson3CounterResultParser.toJson(metrics.addedDVs(), gen);
    }

    if (null != metrics.removedDeleteFiles()) {
      gen.writeName(CommitMetricsResult.REMOVED_DELETE_FILES);
      Jackson3CounterResultParser.toJson(metrics.removedDeleteFiles(), gen);
    }

    if (null != metrics.removedPositionalDeleteFiles()) {
      gen.writeName(CommitMetricsResult.REMOVED_POS_DELETE_FILES);
      Jackson3CounterResultParser.toJson(metrics.removedPositionalDeleteFiles(), gen);
    }

    if (null != metrics.removedDVs()) {
      gen.writeName(CommitMetricsResult.REMOVED_DVS);
      Jackson3CounterResultParser.toJson(metrics.removedDVs(), gen);
    }

    if (null != metrics.removedEqualityDeleteFiles()) {
      gen.writeName(CommitMetricsResult.REMOVED_EQ_DELETE_FILES);
      Jackson3CounterResultParser.toJson(metrics.removedEqualityDeleteFiles(), gen);
    }

    if (null != metrics.totalDeleteFiles()) {
      gen.writeName(CommitMetricsResult.TOTAL_DELETE_FILES);
      Jackson3CounterResultParser.toJson(metrics.totalDeleteFiles(), gen);
    }

    if (null != metrics.addedRecords()) {
      gen.writeName(CommitMetricsResult.ADDED_RECORDS);
      Jackson3CounterResultParser.toJson(metrics.addedRecords(), gen);
    }

    if (null != metrics.removedRecords()) {
      gen.writeName(CommitMetricsResult.REMOVED_RECORDS);
      Jackson3CounterResultParser.toJson(metrics.removedRecords(), gen);
    }

    if (null != metrics.totalRecords()) {
      gen.writeName(CommitMetricsResult.TOTAL_RECORDS);
      Jackson3CounterResultParser.toJson(metrics.totalRecords(), gen);
    }

    if (null != metrics.addedFilesSizeInBytes()) {
      gen.writeName(CommitMetricsResult.ADDED_FILE_SIZE_BYTES);
      Jackson3CounterResultParser.toJson(metrics.addedFilesSizeInBytes(), gen);
    }

    if (null != metrics.removedFilesSizeInBytes()) {
      gen.writeName(CommitMetricsResult.REMOVED_FILE_SIZE_BYTES);
      Jackson3CounterResultParser.toJson(metrics.removedFilesSizeInBytes(), gen);
    }

    if (null != metrics.totalFilesSizeInBytes()) {
      gen.writeName(CommitMetricsResult.TOTAL_FILE_SIZE_BYTES);
      Jackson3CounterResultParser.toJson(metrics.totalFilesSizeInBytes(), gen);
    }

    if (null != metrics.addedPositionalDeletes()) {
      gen.writeName(CommitMetricsResult.ADDED_POS_DELETES);
      Jackson3CounterResultParser.toJson(metrics.addedPositionalDeletes(), gen);
    }

    if (null != metrics.removedPositionalDeletes()) {
      gen.writeName(CommitMetricsResult.REMOVED_POS_DELETES);
      Jackson3CounterResultParser.toJson(metrics.removedPositionalDeletes(), gen);
    }

    if (null != metrics.totalPositionalDeletes()) {
      gen.writeName(CommitMetricsResult.TOTAL_POS_DELETES);
      Jackson3CounterResultParser.toJson(metrics.totalPositionalDeletes(), gen);
    }

    if (null != metrics.addedEqualityDeletes()) {
      gen.writeName(CommitMetricsResult.ADDED_EQ_DELETES);
      Jackson3CounterResultParser.toJson(metrics.addedEqualityDeletes(), gen);
    }

    if (null != metrics.removedEqualityDeletes()) {
      gen.writeName(CommitMetricsResult.REMOVED_EQ_DELETES);
      Jackson3CounterResultParser.toJson(metrics.removedEqualityDeletes(), gen);
    }

    if (null != metrics.totalEqualityDeletes()) {
      gen.writeName(CommitMetricsResult.TOTAL_EQ_DELETES);
      Jackson3CounterResultParser.toJson(metrics.totalEqualityDeletes(), gen);
    }

    if (null != metrics.manifestsCreated()) {
      gen.writeName(CommitMetricsResult.CREATED_MANIFESTS_COUNT);
      Jackson3CounterResultParser.toJson(metrics.manifestsCreated(), gen);
    }

    if (null != metrics.manifestsReplaced()) {
      gen.writeName(CommitMetricsResult.REPLACED_MANIFESTS_COUNT);
      Jackson3CounterResultParser.toJson(metrics.manifestsReplaced(), gen);
    }

    if (null != metrics.manifestsKept()) {
      gen.writeName(CommitMetricsResult.KEPT_MANIFESTS_COUNT);
      Jackson3CounterResultParser.toJson(metrics.manifestsKept(), gen);
    }

    if (null != metrics.manifestEntriesProcessed()) {
      gen.writeName(CommitMetricsResult.PROCESSED_MANIFEST_ENTRY_COUNT);
      Jackson3CounterResultParser.toJson(metrics.manifestEntriesProcessed(), gen);
    }

    gen.writeEndObject();
  }

  static CommitMetricsResult fromJson(JsonNode json) {
    Preconditions.checkArgument(null != json, "Cannot parse commit metrics from null object");
    Preconditions.checkArgument(
        json.isObject(), "Cannot parse commit metrics from non-object: %s", json);

    return ImmutableCommitMetricsResult.builder()
        .attempts(Jackson3CounterResultParser.fromJson(CommitMetrics.ATTEMPTS, json))
        .totalDuration(Jackson3TimerResultParser.fromJson(CommitMetrics.TOTAL_DURATION, json))
        .addedDataFiles(
            Jackson3CounterResultParser.fromJson(CommitMetricsResult.ADDED_DATA_FILES, json))
        .removedDataFiles(
            Jackson3CounterResultParser.fromJson(CommitMetricsResult.REMOVED_DATA_FILES, json))
        .totalDataFiles(
            Jackson3CounterResultParser.fromJson(CommitMetricsResult.TOTAL_DATA_FILES, json))
        .addedDeleteFiles(
            Jackson3CounterResultParser.fromJson(CommitMetricsResult.ADDED_DELETE_FILES, json))
        .addedEqualityDeleteFiles(
            Jackson3CounterResultParser.fromJson(CommitMetricsResult.ADDED_EQ_DELETE_FILES, json))
        .addedPositionalDeleteFiles(
            Jackson3CounterResultParser.fromJson(CommitMetricsResult.ADDED_POS_DELETE_FILES, json))
        .addedDVs(Jackson3CounterResultParser.fromJson(CommitMetricsResult.ADDED_DVS, json))
        .removedEqualityDeleteFiles(
            Jackson3CounterResultParser.fromJson(CommitMetricsResult.REMOVED_EQ_DELETE_FILES, json))
        .removedPositionalDeleteFiles(
            Jackson3CounterResultParser.fromJson(
                CommitMetricsResult.REMOVED_POS_DELETE_FILES, json))
        .removedDVs(Jackson3CounterResultParser.fromJson(CommitMetricsResult.REMOVED_DVS, json))
        .removedDeleteFiles(
            Jackson3CounterResultParser.fromJson(CommitMetricsResult.REMOVED_DELETE_FILES, json))
        .totalDeleteFiles(
            Jackson3CounterResultParser.fromJson(CommitMetricsResult.TOTAL_DELETE_FILES, json))
        .addedRecords(Jackson3CounterResultParser.fromJson(CommitMetricsResult.ADDED_RECORDS, json))
        .removedRecords(
            Jackson3CounterResultParser.fromJson(CommitMetricsResult.REMOVED_RECORDS, json))
        .totalRecords(Jackson3CounterResultParser.fromJson(CommitMetricsResult.TOTAL_RECORDS, json))
        .addedFilesSizeInBytes(
            Jackson3CounterResultParser.fromJson(CommitMetricsResult.ADDED_FILE_SIZE_BYTES, json))
        .removedFilesSizeInBytes(
            Jackson3CounterResultParser.fromJson(CommitMetricsResult.REMOVED_FILE_SIZE_BYTES, json))
        .totalFilesSizeInBytes(
            Jackson3CounterResultParser.fromJson(CommitMetricsResult.TOTAL_FILE_SIZE_BYTES, json))
        .addedPositionalDeletes(
            Jackson3CounterResultParser.fromJson(CommitMetricsResult.ADDED_POS_DELETES, json))
        .removedPositionalDeletes(
            Jackson3CounterResultParser.fromJson(CommitMetricsResult.REMOVED_POS_DELETES, json))
        .totalPositionalDeletes(
            Jackson3CounterResultParser.fromJson(CommitMetricsResult.TOTAL_POS_DELETES, json))
        .addedEqualityDeletes(
            Jackson3CounterResultParser.fromJson(CommitMetricsResult.ADDED_EQ_DELETES, json))
        .removedEqualityDeletes(
            Jackson3CounterResultParser.fromJson(CommitMetricsResult.REMOVED_EQ_DELETES, json))
        .totalEqualityDeletes(
            Jackson3CounterResultParser.fromJson(CommitMetricsResult.TOTAL_EQ_DELETES, json))
        .manifestsCreated(
            Jackson3CounterResultParser.fromJson(CommitMetricsResult.CREATED_MANIFESTS_COUNT, json))
        .manifestsReplaced(
            Jackson3CounterResultParser.fromJson(
                CommitMetricsResult.REPLACED_MANIFESTS_COUNT, json))
        .manifestsKept(
            Jackson3CounterResultParser.fromJson(CommitMetricsResult.KEPT_MANIFESTS_COUNT, json))
        .manifestEntriesProcessed(
            Jackson3CounterResultParser.fromJson(
                CommitMetricsResult.PROCESSED_MANIFEST_ENTRY_COUNT, json))
        .build();
  }
}
