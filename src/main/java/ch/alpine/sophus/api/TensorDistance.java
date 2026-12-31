// code by jph, gemini
package ch.alpine.sophus.api;

import ch.alpine.tensor.Scalar;
import ch.alpine.tensor.Tensor;

/** Computes the distance from a given {@link Tensor} query point to a fixed
 * reference object (such as a point, geodesic line, or segment) encapsulated
 * by the implementation.
 *
 * <p>Implementations are expected to return a non-negative {@link Scalar}
 * expressed in the metric or coordinate convention of the underlying space. */
@FunctionalInterface
public interface TensorDistance {
  /** Evaluates the distance from {@code r} to the reference object represented
   * by this instance.
   *
   * @param r query point or coordinate tensor
   * @return distance from {@code r} to the reference object */
  Scalar distance(Tensor r);
}
