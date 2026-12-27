// code by jph
package ch.alpine.sophus.bm;

import java.io.Serializable;
import java.util.PriorityQueue;

import ch.alpine.sophus.api.GeodesicSpace;
import ch.alpine.sophus.hs.spd.SpdPhongMean;
import ch.alpine.tensor.Scalar;
import ch.alpine.tensor.Scalars;
import ch.alpine.tensor.Tensor;
import ch.alpine.tensor.alg.VectorQ;
import ch.alpine.tensor.chq.AffineVectorQ;
import ch.alpine.tensor.mat.Tolerance;
import ch.alpine.tensor.sca.Abs;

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
public record ReducingMeanEstimate(GeodesicSpace geodesicSpace) implements MeanEstimate, Serializable {
  /** @return */
  @Override
  public Tensor estimate(Tensor sequence, Tensor weights) {
    AffineVectorQ.INSTANCE.require(weights);
    VectorQ.requireLength(weights, sequence.length());
    PriorityQueue<WPoint> priorityQueue = new PriorityQueue<>();
    int index = 0;
    for (Tensor point : sequence) {
      Scalar weight = weights.Get(index);
      // ignore weights that are effectively zero
      if (!Tolerance.CHOP.isZero(weight))
        priorityQueue.add(new WPoint(weight, point));
      ++index;
    }
    while (1 < priorityQueue.size()) {
      WPoint wPoint0 = priorityQueue.poll(); // may be zero
      WPoint wPoint1 = priorityQueue.poll(); // guaranteed to be non-zero
      boolean s01 = wPoint0.split(geodesicSpace, wPoint1, priorityQueue);
      if (!s01) {
        WPoint wPoint2 = priorityQueue.poll();
        boolean s02 = wPoint0.split(geodesicSpace, wPoint2, priorityQueue);
        if (s02)
          priorityQueue.add(wPoint1);
        else {
          boolean s12 = wPoint1.split(geodesicSpace, wPoint2, priorityQueue);
          if (s12)
            priorityQueue.add(wPoint0);
          else
            throw new IllegalStateException();
        }
      }
    }
    return priorityQueue.poll().point;
  }

  private record WPoint(Scalar weight, Tensor point) implements Comparable<WPoint> {
    public boolean split(GeodesicSpace geodesicSpace, WPoint wPoint, PriorityQueue<WPoint> priorityQueue) {
      Scalar total = weight.add(wPoint.weight);
      if (Scalars.nonZero(total)) {
        Tensor split = geodesicSpace.split(point, wPoint.point, wPoint.weight.divide(total));
        priorityQueue.add(new WPoint(total, split));
        return true;
      }
      return false;
    }

    @Override // from Comparable
    public int compareTo(WPoint wPoint) {
      return Scalars.compare(Abs.FUNCTION.apply(weight), Abs.FUNCTION.apply(wPoint.weight));
    }
  }
}
