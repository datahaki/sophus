// code by gemini, jph
package ch.alpine.sophus.hs.s;

import java.io.Serializable;

import ch.alpine.sophus.api.LineDistance;
import ch.alpine.sophus.api.TensorDistance;
import ch.alpine.tensor.Scalar;
import ch.alpine.tensor.Scalars;
import ch.alpine.tensor.Tensor;
import ch.alpine.tensor.lie.TensorProduct;
import ch.alpine.tensor.mat.IdentityMatrix;
import ch.alpine.tensor.mat.Tolerance;
import ch.alpine.tensor.nrm.Vector2Norm;
import ch.alpine.tensor.red.Min;
import ch.alpine.tensor.sca.Sign;

public enum SnSegmentDistance implements LineDistance {
  INSTANCE;

  @Override // from LineDistance
  public TensorDistance distanceToLine(Tensor p, Tensor q) {
    return new SegmentNormImpl(p, q);
  }

  private static final class SegmentNormImpl implements TensorDistance, Serializable {
    private final Tensor p;
    private final Tensor q;
    private final Tensor m;
    private final Tensor normalAtP;
    private final Tensor normalAtQ;
    private final boolean degenerate;

    SegmentNormImpl(Tensor p, Tensor q) {
      this.p = p;
      this.q = q;
      Tensor idPp = IdentityMatrix.of(p.length()).subtract(TensorProduct.of(p, p));
      Tensor qOrthP = idPp.dot(q);
      Scalar qOrthNorm = Vector2Norm.of(qOrthP);
      
      if (degenerate = Tolerance.CHOP.isZero(qOrthNorm)) {
        m = null;
        normalAtP = null;
        normalAtQ = null;
        return;
      }
      Tensor qn = qOrthP.divide(qOrthNorm);
      m = idPp.subtract(TensorProduct.of(qn, qn));
      // Tolerance.CHOP.requireZero(StaticHelper.distance(m, p));
      // Tolerance.CHOP.requireZero(StaticHelper.distance(m, q));
      Tensor idQq = IdentityMatrix.of(q.length()).subtract(TensorProduct.of(q, q));
      Tensor nP = Vector2Norm.NORMALIZE.apply(idQq.dot(qn));
      if (Sign.isNegative((Scalar) p.dot(nP)))
        nP = nP.negate();
      normalAtP = nP;
      Tensor pOrthQ = Vector2Norm.NORMALIZE.apply(idQq.dot(p));
      Tensor nQ = Vector2Norm.NORMALIZE.apply(idPp.dot(pOrthQ));
      if (Sign.isNegative((Scalar) q.dot(nQ)))
        nQ = nQ.negate();
      normalAtQ = nQ;
    }

    @Override // from TensorNorm
    public Scalar distance(Tensor r) {
      if (degenerate)
        return SnManifold.INSTANCE.distance(r, p);
      if (Sign.isNegative((Scalar) r.dot(normalAtP)) || Sign.isNegative((Scalar) r.dot(normalAtQ)))
        return Min.of(SnManifold.INSTANCE.distance(r, q), SnManifold.INSTANCE.distance(r, p));
      return StaticHelper.distance(m, r);
    }
  }
}
