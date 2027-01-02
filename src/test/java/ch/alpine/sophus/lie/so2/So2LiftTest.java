// code by jph
package ch.alpine.sophus.lie.so2;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import ch.alpine.tensor.RealScalar;
import ch.alpine.tensor.Tensor;
import ch.alpine.tensor.Tensors;
import ch.alpine.tensor.alg.Last;
import ch.alpine.tensor.sca.Chop;
import ch.alpine.tensor.sca.Sign;

class So2LiftTest {
  @Test
  void testSimple() {
    Tensor vector = Tensors.vector(1, 2, 3, -3, -2, -1, 0, -1, -2, -3, 3, 2);
    Tensor tensor = So2Lift.of(vector);
    tensor.maps(Sign::requirePositiveOrZero);
    Chop._12.requireClose(tensor.get(3), RealScalar.of(3.2831853071795862));
    assertEquals(Last.of(tensor), RealScalar.of(2));
  }

  @Test
  void testInstance() {
    So2Lift so2Lift = new So2Lift();
    assertEquals(so2Lift.apply(RealScalar.NEGATIVE_ONE), RealScalar.NEGATIVE_ONE);
  }
}
