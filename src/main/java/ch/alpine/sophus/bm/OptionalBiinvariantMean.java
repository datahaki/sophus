// code by jph
package ch.alpine.sophus.bm;

import java.io.Serializable;
import java.util.Optional;

import ch.alpine.tensor.Tensor;

public record OptionalBiinvariantMean(BiinvariantMean biinvariantMean) implements Serializable {
  /** @param sequence
   * @param weights
   * @return */
  public Optional<Tensor> attempt(Tensor sequence, Tensor weights) {
    try {
      return Optional.of(biinvariantMean.mean(sequence, weights));
    } catch (Exception exception) {
      return Optional.empty();
    }
  }
}
