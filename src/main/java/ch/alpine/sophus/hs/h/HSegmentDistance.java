// code by gemini
package ch.alpine.sophus.hs.h;

import java.io.Serializable;

import ch.alpine.sophus.api.LineDistance;
import ch.alpine.sophus.api.TensorDistance;
import ch.alpine.tensor.RealScalar;
import ch.alpine.tensor.Scalar;
import ch.alpine.tensor.Tensor;
import ch.alpine.tensor.mat.Tolerance;
import ch.alpine.tensor.red.Max;
import ch.alpine.tensor.red.Min;
import ch.alpine.tensor.sca.Clips;
import ch.alpine.tensor.sca.Sign;
import ch.alpine.tensor.sca.tri.ArcCosh;
import ch.alpine.tensor.sca.tri.ArcTanh;
import ch.alpine.tensor.sca.tri.Cosh;
import ch.alpine.tensor.sca.tri.Sinh;

public enum HSegmentDistance implements LineDistance {
  INSTANCE;

  @Override // from LineDistance
  public TensorDistance distanceToLine(Tensor p, Tensor q) {
    return new SegmentDistanceImpl(p, q);
  }

  private static final class SegmentDistanceImpl implements TensorDistance, Serializable {
    private static final Scalar BOUND = RealScalar.ONE.subtract(RealScalar.of(1e-12));
    private final Tensor u;
    private final Tensor v;
    private final Tensor ePQ;
    private final Scalar length;
    private final boolean degenerate;

    SegmentDistanceImpl(Tensor p, Tensor q) {
      u = new HWeierstrassCoordinate(p).toPoint();
      v = new HWeierstrassCoordinate(q).toPoint();
      length = hyperbolicDistance(u, v);
      degenerate = Tolerance.CHOP.isZero(length);
      if (degenerate)
        ePQ = null;
      else {
        Scalar uv = LBilinearForm.INSTANCE.formEval(u, v);
        ePQ = v.add(u.multiply(uv)).divide(Sinh.FUNCTION.apply(length));
      }
    }

    private static Scalar hyperbolicDistance(Tensor a, Tensor b) {
      Scalar coshDist = LBilinearForm.INSTANCE.formEval(a, b).negate();
      return ArcCosh.FUNCTION.apply(Max.of(RealScalar.ONE, coshDist));
    }

    private Tensor pointAt(Scalar s) {
      return u.multiply(Cosh.FUNCTION.apply(s)).add(ePQ.multiply(Sinh.FUNCTION.apply(s)));
    }

    @Override // from TensorNorm
    public Scalar distance(Tensor r) {
      Tensor w = new HWeierstrassCoordinate(r).toPoint();
      if (degenerate)
        return hyperbolicDistance(w, u);
      Scalar alpha = LBilinearForm.INSTANCE.formEval(w, u).negate();
      if (Sign.isNegativeOrZero(alpha))
        return Min.of(hyperbolicDistance(w, u), hyperbolicDistance(w, v));
      Scalar ratio = Clips.interval(BOUND.negate(), BOUND).apply(LBilinearForm.INSTANCE.formEval(w, ePQ).divide(alpha));
      Scalar s = Clips.interval(RealScalar.ZERO, length).apply(ArcTanh.FUNCTION.apply(ratio));
      return hyperbolicDistance(w, pointAt(s));
    }
  }
}
