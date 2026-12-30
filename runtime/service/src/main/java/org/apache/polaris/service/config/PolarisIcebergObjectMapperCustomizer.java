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

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.core.StreamReadConstraints;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.jackson.JsonMapperBuilderCustomizer;
import io.quarkus.runtime.configuration.MemorySize;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.apache.iceberg.rest.RESTSerializers;
import org.apache.polaris.iceberg.jackson3.IcebergJackson3Module;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

@Singleton
public class PolarisIcebergObjectMapperCustomizer implements JsonMapperBuilderCustomizer {
  private final long maxBodySize;

  @Inject
  public PolarisIcebergObjectMapperCustomizer(
      @ConfigProperty(name = "quarkus.http.limits.max-body-size") String maxBodySize) {
    this.maxBodySize = MemorySize.of(maxBodySize).asLongValue();
  }

  public PolarisIcebergObjectMapperCustomizer() {
    this.maxBodySize = MemorySize.of("1M").asLongValue();
  }

  /** Provides the legacy mapper still used by non-REST event and configuration integrations. */
  @Produces
  @Singleton
  public ObjectMapper legacyObjectMapper() {
    ObjectMapper objectMapper = new ObjectMapper();
    customize(objectMapper);
    return objectMapper;
  }

  @Override
  public void customize(JsonMapper.Builder builder) {
    builder
        .changeDefaultVisibility(v -> v.withFieldVisibility(JsonAutoDetect.Visibility.ANY))
        .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
        .propertyNamingStrategy(PropertyNamingStrategies.KEBAB_CASE)
        .addModule(new IcebergJackson3Module())
        .addModule(new ManagementJackson3Module());
  }

  /** Compatibility hook for non-REST Jackson 2 consumers that have not migrated to Jackson 3. */
  public void customize(ObjectMapper objectMapper) {
    objectMapper.setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY);
    objectMapper.configure(
        com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    objectMapper.setPropertyNamingStrategy(
        com.fasterxml.jackson.databind.PropertyNamingStrategies.KEBAB_CASE);
    RESTSerializers.registerAll(objectMapper);
    Serializers.registerSerializers(objectMapper);
    objectMapper
        .getFactory()
        .setStreamReadConstraints(
            StreamReadConstraints.builder().maxDocumentLength(maxBodySize).build());
  }
}
