/*
 * Copyright contributors to Besu.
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
package org.hyperledger.besu.ethereum.api.jsonrpc.methods;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hyperledger.besu.datatypes.HardforkId.MainnetHardforkId.AMSTERDAM;
import static org.hyperledger.besu.datatypes.HardforkId.MainnetHardforkId.BOGOTA;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.hyperledger.besu.consensus.merge.blockcreation.MergeMiningCoordinator;
import org.hyperledger.besu.ethereum.ProtocolContext;
import org.hyperledger.besu.ethereum.api.jsonrpc.RpcMethod;
import org.hyperledger.besu.ethereum.api.jsonrpc.internal.methods.JsonRpcMethod;
import org.hyperledger.besu.ethereum.blockcreation.MiningCoordinator;
import org.hyperledger.besu.ethereum.eth.manager.EthPeers;
import org.hyperledger.besu.ethereum.eth.transactions.TransactionPool;
import org.hyperledger.besu.ethereum.mainnet.ProtocolSchedule;
import org.hyperledger.besu.plugin.services.MetricsSystem;

import java.util.Map;
import java.util.Optional;

import io.vertx.core.Vertx;
import org.junit.jupiter.api.Test;

class ExecutionEngineJsonRpcMethodsTest {

  @Test
  void shouldNotRegisterBogotaMethodsWhenBogotaIsNotScheduled() {
    final Map<String, JsonRpcMethod> engineMethods =
        createEngineMethods(Optional.of(0L), Optional.empty());

    assertThat(engineMethods)
        .containsKeys(
            RpcMethod.ENGINE_EXCHANGE_CAPABILITIES.getMethodName(),
            RpcMethod.ENGINE_PREPARE_PAYLOAD_DEBUG.getMethodName(),
            RpcMethod.ENGINE_GET_PAYLOAD_V6.getMethodName(),
            RpcMethod.ENGINE_NEW_PAYLOAD_V5.getMethodName(),
            RpcMethod.ENGINE_FORKCHOICE_UPDATED_V4.getMethodName())
        .doesNotContainKeys(
            RpcMethod.ENGINE_FORKCHOICE_UPDATED_V5.getMethodName(),
            RpcMethod.ENGINE_NEW_PAYLOAD_V6.getMethodName(),
            RpcMethod.ENGINE_GET_INCLUSION_LIST_V1.getMethodName());
  }

  @Test
  void shouldRegisterBogotaMethodsWhenBogotaIsScheduled() {
    final Map<String, JsonRpcMethod> engineMethods =
        createEngineMethods(Optional.of(0L), Optional.of(1L));

    assertThat(engineMethods)
        .containsKeys(
            RpcMethod.ENGINE_FORKCHOICE_UPDATED_V5.getMethodName(),
            RpcMethod.ENGINE_NEW_PAYLOAD_V6.getMethodName(),
            RpcMethod.ENGINE_GET_INCLUSION_LIST_V1.getMethodName());
  }

  private Map<String, JsonRpcMethod> createEngineMethods(
      final Optional<Long> amsterdamMilestone, final Optional<Long> bogotaMilestone) {
    final MiningCoordinator miningCoordinator = mock(MergeMiningCoordinator.class);
    when(miningCoordinator.isCompatibleWithEngineApi()).thenReturn(true);

    final ProtocolSchedule protocolSchedule = mock(ProtocolSchedule.class);
    when(protocolSchedule.milestoneFor(any())).thenReturn(Optional.empty());
    when(protocolSchedule.milestoneFor(AMSTERDAM)).thenReturn(amsterdamMilestone);
    when(protocolSchedule.milestoneFor(BOGOTA)).thenReturn(bogotaMilestone);

    return new ExecutionEngineJsonRpcMethods(
            miningCoordinator,
            protocolSchedule,
            mock(ProtocolContext.class),
            mock(EthPeers.class),
            mock(Vertx.class),
            "testClient",
            "testCommit",
            mock(TransactionPool.class),
            mock(MetricsSystem.class))
        .create();
  }
}
