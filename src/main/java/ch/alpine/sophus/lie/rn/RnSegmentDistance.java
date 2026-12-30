// code by gemini
package ch.alpine.sophus.lie.rn;

import ch.alpine.sophus.api.LineDistance;
import ch.alpine.sophus.api.TensorDistance;
import ch.alpine.sophus.math.VectorProjection;
import ch.alpine.tensor.Scalar;
import ch.alpine.tensor.Tensor;
import ch.alpine.tensor.api.TensorUnaryOperator;
import ch.alpine.tensor.nrm.NormalizeUnlessZero;
import ch.alpine.tensor.nrm.Vector2Norm;
import ch.alpine.tensor.sca.Sign;

public enum RnSegmentDistance implements LineDistance {
  INSTANCE;

  private static final TensorUnaryOperator NORMALIZE = NormalizeUnlessZero.with(Vector2Norm::of);

  @Override // from LineDistance
  public TensorDistance distanceToLine(Tensor p, Tensor q) {
    return new SegmentNormImpl(p, q);
  }

  private static class SegmentNormImpl implements TensorDistance {
    private final Tensor p;
    private final Tensor q;
    private final Tensor v;
    private final TensorUnaryOperator projection;

    public SegmentNormImpl(Tensor p, Tensor q) {
      this.p = p;
      this.q = q;
      v = q.subtract(p);
      projection = VectorProjection.on(NORMALIZE.apply(v));
    }

    @Override // from TensorNorm
    public Scalar distance(Tensor d) {
      Tensor dp = d.subtract(p);
      if (Sign.isNegativeOrZero((Scalar) dp.dot(v)))
        return Vector2Norm.of(dp);
      Tensor dq = d.subtract(q);
      if (Sign.isPositiveOrZero((Scalar) dq.dot(v)))
        return Vector2Norm.of(dq);
      return Vector2Norm.of(dp.subtract(projection.apply(dp)));
    }
  }
}
