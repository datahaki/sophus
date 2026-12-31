package ch.alpine.sophus.hs.h;

import java.io.Serializable;

import ch.alpine.sophus.api.LineDistance;
import ch.alpine.sophus.api.TensorDistance;
import ch.alpine.tensor.RealScalar;
import ch.alpine.tensor.Scalar;
import ch.alpine.tensor.Scalars;
import ch.alpine.tensor.Tensor;
import ch.alpine.tensor.mat.Tolerance;
import ch.alpine.tensor.red.Max;
import ch.alpine.tensor.sca.Sign;
import ch.alpine.tensor.sca.tri.ArcCosh;
import ch.alpine.tensor.sca.tri.Cosh;
import ch.alpine.tensor.sca.tri.Sinh;

public enum HSegmentDistance implements LineDistance {
  INSTANCE;

  @Override // from LineDistance
  public TensorDistance distanceToLine(Tensor p, Tensor q) {
    return new SegmentDistanceImpl(p, q);
  }

  private static final class SegmentDistanceImpl implements TensorDistance, Serializable {
    private final Tensor u;
    private final Tensor v;
    private final Scalar length;
    private final boolean degenerate;
    private final TensorDistance lineDistance;

    SegmentDistanceImpl(Tensor p, Tensor q) {
      HWeierstrassCoordinate pw = new HWeierstrassCoordinate(p);
      HWeierstrassCoordinate qw = new HWeierstrassCoordinate(q);
      u = pw.toPoint();
      v = qw.toPoint();
      length = hyperbolicDistance(u, v);
      degenerate = Scalars.isZero(length) || Tolerance.CHOP.isZero(length);
      lineDistance = degenerate ? null : HLineDistance.INSTANCE.distanceToLine(p, q);
    }

    private static Scalar hyperbolicDistance(Tensor a, Tensor b) {
      Scalar coshDist = LBilinearForm.INSTANCE.formEval(a, b).negate();
      return ArcCosh.FUNCTION.apply(Max.of(RealScalar.ONE, coshDist));
    }

    @Override // from TensorNorm
    public Scalar distance(Tensor r) {
      HWeierstrassCoordinate rw = new HWeierstrassCoordinate(r);
      Tensor w = rw.toPoint();
      if (degenerate)
        return hyperbolicDistance(w, u);
      Scalar du = hyperbolicDistance(w, u);
      Scalar dv = hyperbolicDistance(w, v);
      // Hyperbolic projection coordinate along geodesic from u to v:
      // cosh(dv) = cosh(du)*cosh(L) - sinh(du)*sinh(L)*cos(angle)
      Scalar coshL = Cosh.FUNCTION.apply(length);
      Scalar sinhL = Sinh.FUNCTION.apply(length);
      Scalar coshDu = Cosh.FUNCTION.apply(du);
      Scalar coshDv = Cosh.FUNCTION.apply(dv);
      if (Scalars.isZero(Sinh.FUNCTION.apply(du)))
        return du;
      Scalar sinhDu = Sinh.FUNCTION.apply(du);
      // Projection of w onto ray u -> v (hyperbolic law of cosines)
      Scalar cosAngle = coshDu.multiply(coshL).subtract(coshDv).divide(sinhDu.multiply(sinhL));
      Scalar proj = du.multiply(cosAngle);
      if (Sign.isNegativeOrZero(proj))
        return du;
      if (Scalars.lessThan(length, proj))
        return dv;
      return lineDistance.distance(r);
    }
  }
}
