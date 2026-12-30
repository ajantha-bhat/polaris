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
package org.apache.polaris.service.config;

import io.quarkus.jackson.JsonFactoryBuilderCustomizer;
import io.quarkus.runtime.configuration.MemorySize;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import tools.jackson.core.StreamReadConstraints;
import tools.jackson.core.json.JsonFactoryBuilder;

/** Keep the JSON document limit aligned with the configured HTTP request limit. */
@Singleton
public class PolarisJsonFactoryCustomizer implements JsonFactoryBuilderCustomizer {
  private final long maxBodySize;

  @Inject
  public PolarisJsonFactoryCustomizer(
      @ConfigProperty(name = "quarkus.http.limits.max-body-size") String maxBodySize) {
    this.maxBodySize = MemorySize.of(maxBodySize).asLongValue();
  }

  @Override
  public void customize(JsonFactoryBuilder builder) {
    builder.streamReadConstraints(
        StreamReadConstraints.builder().maxDocumentLength(maxBodySize).build());
  }
}
