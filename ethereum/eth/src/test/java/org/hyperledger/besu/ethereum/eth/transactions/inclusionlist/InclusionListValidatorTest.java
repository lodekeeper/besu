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
package org.hyperledger.besu.ethereum.eth.transactions.inclusionlist;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hyperledger.besu.ethereum.eth.transactions.inclusionlist.InclusionListValidationResult.Status.UNSATISFIED;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import org.hyperledger.besu.crypto.KeyPair;
import org.hyperledger.besu.crypto.SECPPrivateKey;
import org.hyperledger.besu.crypto.SignatureAlgorithm;
import org.hyperledger.besu.crypto.SignatureAlgorithmFactory;
import org.hyperledger.besu.datatypes.Address;
import org.hyperledger.besu.datatypes.Wei;
import org.hyperledger.besu.ethereum.BlockProcessingOutputs;
import org.hyperledger.besu.ethereum.BlockProcessingResult;
import org.hyperledger.besu.ethereum.core.BlockHeader;
import org.hyperledger.besu.ethereum.core.BlockHeaderTestFixture;
import org.hyperledger.besu.ethereum.core.MutableWorldState;
import org.hyperledger.besu.ethereum.core.Transaction;
import org.hyperledger.besu.ethereum.core.TransactionTestFixture;
import org.hyperledger.besu.ethereum.core.encoding.EncodingContext;
import org.hyperledger.besu.ethereum.core.encoding.TransactionEncoder;
import org.hyperledger.besu.ethereum.mainnet.TransactionValidator;
import org.hyperledger.besu.ethereum.mainnet.ValidationResult;
import org.hyperledger.besu.ethereum.mainnet.TransactionValidationParams;
import org.hyperledger.besu.ethereum.transaction.TransactionInvalidReason;
import org.hyperledger.besu.ethereum.worldstate.WorldStateArchive;

import java.math.BigInteger;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

import com.google.common.base.Suppliers;
import org.apache.tuweni.bytes.Bytes;
import org.apache.tuweni.bytes.Bytes32;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class InclusionListValidatorTest {

  private static final Supplier<SignatureAlgorithm> SIGNATURE_ALGORITHM =
      Suppliers.memoize(SignatureAlgorithmFactory::getInstance);
  private static final SECPPrivateKey PRIVATE_KEY =
      SIGNATURE_ALGORITHM
          .get()
          .createPrivateKey(
              Bytes32.fromHexString(
                  "8f2a55949038a9610f50fb23b5883af3b4ecb3c3bb792cbcefbd1542c692be63"));
  private static final KeyPair KEYS =
      new KeyPair(PRIVATE_KEY, SIGNATURE_ALGORITHM.get().createPublicKey(PRIVATE_KEY));

  @Mock private WorldStateArchive worldStateArchive;
  @Mock private MutableWorldState worldState;
  @Mock private TransactionValidator transactionValidator;

  @Test
  void missingTransactionCanBeMarkedUnsatisfiedWithoutAnyBalContext() {
    final InclusionListValidator validator = new InclusionListValidator();
    final BlockHeader blockHeader =
        new BlockHeaderTestFixture().gasLimit(1_000_000L).baseFeePerGas(Wei.ONE).buildHeader();
    final Transaction tx =
        new TransactionTestFixture()
            .to(Optional.of(Address.ZERO))
            .chainId(Optional.of(BigInteger.valueOf(42)))
            .nonce(0)
            .gasPrice(Wei.of(7))
            .gasLimit(50_000L)
            .createTransaction(KEYS);
    final Bytes txBytes = TransactionEncoder.encodeOpaqueBytes(tx, EncodingContext.BLOCK_BODY);

    final BlockProcessingOutputs outputs =
        new BlockProcessingOutputs(null, List.of(), Optional.empty(), Optional.empty(), 100_000L);
    final BlockProcessingResult blockProcessingResult =
        new BlockProcessingResult(Optional.of(outputs));

    when(worldStateArchive.getWorldState(any())).thenReturn(Optional.of(worldState));
    when(transactionValidator.validate(
            eq(tx),
            eq(blockHeader.getBaseFee()),
            eq(Optional.of(Wei.ZERO)),
            any(TransactionValidationParams.class)))
        .thenReturn(ValidationResult.<TransactionInvalidReason>valid());
    when(transactionValidator.validateForSender(eq(tx), any(), any(TransactionValidationParams.class)))
        .thenReturn(ValidationResult.<TransactionInvalidReason>valid());

    final InclusionListValidationResult result =
        validator.validate(
            blockHeader,
            blockProcessingResult,
            worldStateArchive,
            transactionValidator,
            List.of(),
            List.of(txBytes));

    assertThat(result.getStatus()).isEqualTo(UNSATISFIED);
    assertThat(result.getErrorMessage())
        .hasValueSatisfying(msg -> assertThat(msg).contains("could have been included"));
  }
}
