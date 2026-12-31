// code by jph
package ch.alpine.sophus.hs.h;

import java.io.Serializable;

import ch.alpine.sophus.api.LineDistance;
import ch.alpine.sophus.api.TensorDistance;
import ch.alpine.tensor.RealScalar;
import ch.alpine.tensor.Scalar;
import ch.alpine.tensor.Tensor;
import ch.alpine.tensor.mat.Tolerance;
import ch.alpine.tensor.red.Max;
import ch.alpine.tensor.sca.pow.Sqrt;
import ch.alpine.tensor.sca.tri.ArcCosh;

/** distance between line spanned by p and q on S^n and point r on S^n */
public enum HLineDistance implements LineDistance {
  INSTANCE;

  @Override // from LineDistance
  public TensorDistance distanceToLine(Tensor p, Tensor q) {
    return new TensorDistanceImpl(p, q);
  }

  private static final class TensorDistanceImpl implements TensorDistance, Serializable {
    private final Tensor u;
    private final Tensor e1; // null when p and q coincide within tolerance

    TensorDistanceImpl(Tensor p, Tensor q) {
      if (p.length() != q.length())
        throw new IllegalArgumentException("Points must have equal dimension");
      u = new HWeierstrassCoordinate(p).toPoint();
      Tensor v = new HWeierstrassCoordinate(q).toPoint();
      Tensor vOrtho = v.add(u.multiply(LBilinearForm.INSTANCE.formEval(u, v)));
      Scalar normSq = LBilinearForm.INSTANCE.formEval(vOrtho, vOrtho);
      e1 = Tolerance.CHOP.isZero(normSq) ? null : vOrtho.divide(Sqrt.FUNCTION.apply(normSq));
    }

    @Override // from TensorNorm
    public Scalar distance(Tensor r) {
      Tensor w = new HWeierstrassCoordinate(r).toPoint();
      if (e1 == null)
        return hyperbolicDistance(w, u);
      Scalar c0 = LBilinearForm.INSTANCE.formEval(w, u).negate();
      Scalar c1 = LBilinearForm.INSTANCE.formEval(w, e1);
      Tensor proj = u.multiply(c0).add(e1.multiply(c1));
      Scalar projNormSq = LBilinearForm.INSTANCE.formEval(proj, proj).negate();
      Scalar denom = Sqrt.FUNCTION.apply(Max.of(RealScalar.ONE, projNormSq));
      Tensor projUnit = proj.divide(denom);
      return hyperbolicDistance(w, projUnit);
    }

    private static Scalar hyperbolicDistance(Tensor a, Tensor b) {
      Scalar coshDist = LBilinearForm.INSTANCE.formEval(a, b).negate();
      return ArcCosh.FUNCTION.apply(Max.of(RealScalar.ONE, coshDist));
    }
  }
}
// public enum HLineDistance implements LineDistance {
// INSTANCE;
//
// @Override // from LineDistance
// public TensorDistance distanceToLine(Tensor p, Tensor q) {
// return new TensorDistanceImpl(p, q);
// }
//
// private static class TensorDistanceImpl implements TensorDistance, Serializable {
// private final Tensor m;
//
// public TensorDistanceImpl(Tensor p, Tensor q) {
// HWeierstrassCoordinate pw = new HWeierstrassCoordinate(p);
// HWeierstrassCoordinate qw = new HWeierstrassCoordinate(q);
// Tensor A = Tensors.of(pw.toPoint(), qw.toPoint());
// Tensor d = Array.same(RealScalar.ONE, p.length()).append(RealScalar.MINUS_ONE);
// Tensor matrix = TensorMap.of(row -> Times.of(row, d), A);
// // Tensor diag = DiagonalMatrix.full(d);
// // Tensor matrix = A.dot(diag);
// // Tolerance.CHOP.requireClose(matriy, matrix);
// Tensor nullspace = NullSpace.of(matrix);
// Integers.requireEquals(nullspace.length(), 1);
// // TODO implementation restricted to H^2 ORTHOGINALIZE!!!
// Scalar norm = LBilinearForm.INSTANCE.norm(nullspace.get(0));
// Tensor n = nullspace.get(0).divide(norm);
// Scalar normCheck = LBilinearForm.INSTANCE.norm(n);
// Tolerance.CHOP.requireClose(normCheck, RealScalar.ONE);
// m = Tensors.of(n);
// }
//
// @Override // from TensorNorm
// public Scalar distance(Tensor r) {
// HWeierstrassCoordinate rw = new HWeierstrassCoordinate(r);
// Tensor rx = rw.toPoint();
// Tensor vec = TensorMap.of(n -> LBilinearForm.INSTANCE.formEval(n, rx), m);
// return ArcSinh.FUNCTION.apply(Vector2Norm.of(vec));
// }
// }
// }
