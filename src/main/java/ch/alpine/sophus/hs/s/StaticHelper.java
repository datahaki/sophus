// code by jph
package ch.alpine.sophus.hs.s;

import ch.alpine.tensor.Scalar;
import ch.alpine.tensor.Tensor;
import ch.alpine.tensor.nrm.Vector2Norm;
import ch.alpine.tensor.sca.Clips;
import ch.alpine.tensor.sca.tri.ArcSin;

enum StaticHelper {
  ;
  public static Scalar distance(Tensor m, Tensor r) {
    return ArcSin.FUNCTION.apply(Clips.unit().apply(Vector2Norm.of(m.dot(r))));
  }
}
