/*
 * Copyright contributors to Hyperledger Besu.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except in compliance with
 * the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on
 * an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the
 * specific language governing permissions and limitations under the License.
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package org.hyperledger.besu.ethereum.api.jsonrpc.internal.methods.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hyperledger.besu.ethereum.api.jsonrpc.RpcMethod.ENGINE_EXCHANGE_CAPABILITIES;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import org.hyperledger.besu.ethereum.ProtocolContext;
import org.hyperledger.besu.ethereum.api.jsonrpc.RpcMethod;
import org.hyperledger.besu.ethereum.api.jsonrpc.internal.JsonRpcRequest;
import org.hyperledger.besu.ethereum.api.jsonrpc.internal.JsonRpcRequestContext;
import org.hyperledger.besu.ethereum.api.jsonrpc.internal.response.JsonRpcResponse;
import org.hyperledger.besu.ethereum.api.jsonrpc.internal.response.JsonRpcSuccessResponse;
import org.hyperledger.besu.plugin.services.rpc.RpcResponseType;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import io.vertx.core.Vertx;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class EngineExchangeCapabilitiesTest {
  private static final Vertx vertx = Vertx.vertx();

  @Mock private ProtocolContext protocolContext;

  @Mock private EngineCallListener engineCallListener;

  private EngineExchangeCapabilities buildMethod(final Supplier<List<String>> capabilities) {
    return new EngineExchangeCapabilities(vertx, protocolContext, engineCallListener, capabilities);
  }

  @Test
  public void shouldReturnExpectedMethodName() {
    final EngineExchangeCapabilities method = buildMethod(Collections::emptyList);
    assertThat(method.getName()).isEqualTo("engine_exchangeCapabilities");
  }

  @Test
  public void shouldReturnOnlyEnabledEngineMethods() {
    final List<String> enabled =
        List.of(
            RpcMethod.ENGINE_NEW_PAYLOAD_V1.getMethodName(),
            RpcMethod.ENGINE_NEW_PAYLOAD_V2.getMethodName(),
            "nonsense");
    final EngineExchangeCapabilities method = buildMethod(() -> enabled);

    final var response = resp(method, List.of("engine_newPayloadV1"));
    final List<String> result = fromSuccessResp(response);

    assertThat(result)
        .containsExactlyInAnyOrder(
            RpcMethod.ENGINE_NEW_PAYLOAD_V1.getMethodName(),
            RpcMethod.ENGINE_NEW_PAYLOAD_V2.getMethodName());
    verify(engineCallListener, times(1)).executionEngineCalled();
  }

  @Test
  public void shouldNotAdvertiseDisabledMethods() {
    final List<String> enabled =
        List.of(
            RpcMethod.ENGINE_NEW_PAYLOAD_V1.getMethodName(),
            RpcMethod.ENGINE_NEW_PAYLOAD_V2.getMethodName());
    final EngineExchangeCapabilities method = buildMethod(() -> enabled);

    final var response = resp(method, Collections.emptyList());
    final List<String> result = fromSuccessResp(response);

    // Methods that exist in RpcMethod but are not in the enabled set must NOT be advertised
    assertThat(result).doesNotContain(RpcMethod.ENGINE_FORKCHOICE_UPDATED_V5.getMethodName());
    assertThat(result).doesNotContain(RpcMethod.ENGINE_NEW_PAYLOAD_V6.getMethodName());
    assertThat(result).doesNotContain(RpcMethod.ENGINE_GET_INCLUSION_LIST_V1.getMethodName());
  }

  @Test
  public void shouldNotReturnSelfNorPreparePayloadDebug() {
    final List<String> enabled =
        List.of(
            ENGINE_EXCHANGE_CAPABILITIES.getMethodName(),
            RpcMethod.ENGINE_PREPARE_PAYLOAD_DEBUG.getMethodName(),
            RpcMethod.ENGINE_NEW_PAYLOAD_V1.getMethodName());
    final EngineExchangeCapabilities method = buildMethod(() -> enabled);

    final var response = resp(method, Collections.emptyList());
    final List<String> result = fromSuccessResp(response);

    assertThat(result).doesNotContain(ENGINE_EXCHANGE_CAPABILITIES.getMethodName());
    assertThat(result).doesNotContain(RpcMethod.ENGINE_PREPARE_PAYLOAD_DEBUG.getMethodName());
    assertThat(result).contains(RpcMethod.ENGINE_NEW_PAYLOAD_V1.getMethodName());
  }

  private JsonRpcResponse resp(
      final EngineExchangeCapabilities method, final List<String> capabilitiesParam) {
    return method.response(
        new JsonRpcRequestContext(
            new JsonRpcRequest(
                "2.0",
                ENGINE_EXCHANGE_CAPABILITIES.getMethodName(),
                new Object[] {capabilitiesParam})));
  }

  @SuppressWarnings("unchecked")
  private List<String> fromSuccessResp(final JsonRpcResponse resp) {
    assertThat(resp.getType()).isEqualTo(RpcResponseType.SUCCESS);
    return Optional.of(resp)
        .map(JsonRpcSuccessResponse.class::cast)
        .map(JsonRpcSuccessResponse::getResult)
        .map(List.class::cast)
        .get();
  }
}
