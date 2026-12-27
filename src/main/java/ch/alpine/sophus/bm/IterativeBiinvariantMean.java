// code by ob, jph
package ch.alpine.sophus.bm;

import java.io.Serializable;
import java.util.Objects;
import java.util.Optional;

import ch.alpine.sophus.api.Manifold;
import ch.alpine.sophus.hs.HomogeneousSpace;
import ch.alpine.tensor.Tensor;
import ch.alpine.tensor.chq.AffineVectorQ;
import ch.alpine.tensor.mat.Tolerance;
import ch.alpine.tensor.sca.Chop;

/** Barycentric Fixed Point Iteration
 * 
 * Calculates the Biinvariant mean of a sequence in any Lie group by iterating over the implicit
 * formulation of the barycentric equation up until a proximity condition is fulfilled
 * 
 * The reference includes a factor 1/N (perhaps to prevent oscillations?),
 * but we don't see the need to reduce the step size in the iteration.
 * 
 * Reference:
 * "Exponential Barycenters of the Canonical Cartan Connection and Invariant Means on Lie Groups"
 * by Xavier Pennec, Vincent Arsigny, p.19-21, 2012 */
public class IterativeBiinvariantMean implements BiinvariantMean, Serializable {
  private static final int MAX_ITERATIONS = 100;

  /** @param manifold
   * @param chop
   * @param initialGuess
   * @return */
  public static IterativeBiinvariantMean of(Manifold manifold, Chop chop, MeanEstimate initialGuess) {
    return new IterativeBiinvariantMean(manifold, chop, initialGuess);
  }

  /** approximation of biinvariant mean using a geodesic average that has a
   * nested structure based on the weights.
   * 
   * because the result is not invariant under reordering of the input, the
   * implementation should only be used as an initial guess for the iterative
   * fixed point method.
   * 
   * tests have shown empirically for the SPD manifold, that the reducing
   * mean is closer to the exact mean than the {@link SpdPhongMean}
   * 
   * For R^n the ReducingMean coincides with the weighted average.
   * 
   * @param geodesicSpace
   * 
   * @see IterativeBiinvariantMean */
  /** uses arg max of weights in sequence as initial guess
   * 
   * @param homogeneousSpace
   * @param chop
   * @return */
  public static IterativeBiinvariantMean argmax(Manifold manifold, Chop chop) {
    return of(manifold, chop, ArgMaxMeanEstimate.INSTANCE);
  }

  public static IterativeBiinvariantMean argmax(Manifold manifold) {
    return argmax(manifold, Tolerance.CHOP);
  }

  /** @param homogeneousSpace
   * @param chop
   * @return */
  public static IterativeBiinvariantMean reduce(HomogeneousSpace homogeneousSpace, Chop chop) {
    return new IterativeBiinvariantMean(homogeneousSpace, chop, new ReducingMeanEstimate(homogeneousSpace));
  }

  // ---
  private final Manifold manifold;
  private final Chop chop;
  private final MeanEstimate meanEstimate;

  private IterativeBiinvariantMean(Manifold manifold, Chop chop, MeanEstimate meanEstimate) {
    this.manifold = manifold;
    this.chop = Objects.requireNonNull(chop);
    this.meanEstimate = Objects.requireNonNull(meanEstimate);
  }

  @Override // from BiinvariantMean
  public Tensor mean(Tensor sequence, Tensor weights) {
    AffineVectorQ.INSTANCE.require(weights);
    return apply(sequence, weights).orElseThrow();
  }

  /** @param sequence
   * @param weights
   * @return approximate biinvariant mean, or empty if convergence fail */
  public final Optional<Tensor> apply(Tensor sequence, Tensor weights) {
    Tensor shifted = meanEstimate.estimate(sequence, weights); // initial guess
    // TODO adaptive... continue as long as error decreases!
    for (int iteration = 0; iteration < MAX_ITERATIONS; ++iteration) {
      MeanDefect meanDefect = MeanDefect.of(sequence, weights, manifold.tangentSpace(shifted));
      shifted = meanDefect.shifted();
      if (chop.allZero(meanDefect.tangent()))
        return Optional.of(shifted);
    }
    return Optional.empty();
  }
}
