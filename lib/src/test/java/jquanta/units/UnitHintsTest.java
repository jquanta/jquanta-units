package jquanta.units;

import org.djunits.quantity.Acceleration;
import org.djunits.quantity.Area;
import org.djunits.quantity.Duration;
import org.djunits.quantity.ElectricalResistance;
import org.djunits.quantity.Energy;
import org.djunits.quantity.Force;
import org.djunits.quantity.Length;
import org.djunits.quantity.Mass;
import org.djunits.quantity.Speed;
import org.djunits.quantity.Torque;
import org.djunits.quantity.Volume;
import org.djunits.quantity.def.Quantity;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class UnitHintsTest {

    private static final Mass MASS = new Mass(70, Mass.Unit.kg);
    private static final Speed SPEED = new Speed(3, Speed.Unit.m_s);
    private static final Length DISTANCE = new Length(5, Length.Unit.km);
    private static final Duration TIME = new Duration(20, Duration.Unit.min);

    @Test
    public void testAs() {
        Energy energy = UnitHints.as(MASS.multiply(SPEED).multiply(SPEED), Energy.class);
        assertEquals(630, energy.si(), 1e-9);
        assertEquals(DISTANCE.si() / TIME.si(), UnitHints.as(DISTANCE.divide((Quantity<?>) TIME), Speed.class).si(), 1e-12);
    }

    @Test
    public void testAsExplains() {
        assertEquals("This is a momentum (kg·m/s), and not a force (kg·m/s²). Try to divide it by a duration.",
                wrong(MASS.multiply(SPEED), Force.class));
        assertEquals("This is a momentum (kg·m/s), and not an energy (kg·m²/s²). Try to multiply it by a speed.",
                wrong(MASS.multiply(SPEED), Energy.class));
        assertEquals("This is a length (m), and not an acceleration (m/s²). Try to divide it twice by a duration.",
                wrong(DISTANCE, Acceleration.class));
        assertEquals("This is a length (m), and not a volume (m³). Try to multiply it by an area.", wrong(DISTANCE, Volume.class));
        assertEquals("This is something in s/m, and not a speed (m/s). Did you divide the wrong way around?",
                wrong(TIME.divide((Quantity<?>) DISTANCE), Speed.class));
        assertEquals("This is a number without a unit, and not a speed (m/s). Try to multiply it by a speed.",
                wrong(DISTANCE.divide((Quantity<?>) DISTANCE), Speed.class));
        assertEquals("This is a speed (m/s), and not an electrical resistance (kg·m²/(s³·A²)).",
                wrong(SPEED, ElectricalResistance.class));
        assertEquals("This is a torque (kg·m²/s²), and not a force (kg·m/s²). Try to divide it by a length.",
                wrong(new Torque(3, Torque.Unit.Nm), Force.class));
    }

    @Test
    public void testAdding() {
        assertEquals(Optional.of("You can't add or subtract a length (m) and a duration (s): only quantities of the same kind. "
                + "If you divide them, you get a speed."), UnitHints.adding(DISTANCE, TIME));
        assertEquals(Optional.of("You can't add or subtract a length (m) and an area (m²): only quantities of the same kind. "
                + "If you multiply them, you get a volume."), UnitHints.adding(DISTANCE, new Area(2, Area.Unit.m2)));
        assertEquals(Optional.empty(), UnitHints.adding(DISTANCE, DISTANCE));
    }

    @Test
    public void testAnswerWithTheWrongSize() {
        assertEquals(Optional.of("Your answer is about 3.6 times too large. Did you mix up km/h and m/s?"), times(3.6));
        assertEquals(Optional.of("Your answer is about 3.6 times too small. Did you mix up km/h and m/s?"), times(1 / 3.6));
        assertEquals(Optional.of("Your answer is about 1000 times too small. Did you mix up a unit with and without kilo or milli, "
                + "such as km and m?"), times(0.001));
        assertEquals(Optional.of("Your answer is about 57.3 times too large. Did you mix up degrees and radians?"),
                times(Math.toDegrees(1)));
        assertEquals(Optional.of("The number is right, but the minus sign is not."), times(-1));
    }

    @Test
    public void testNothingToSay() {
        for (double number : new double[] {1, 1.001, 0, 7, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertEquals(Optional.empty(), times(number));
        }
        assertEquals(Optional.empty(), UnitHints.answer(SPEED, new Speed(0, Speed.Unit.m_s)));
        // 3.6 only means something for a speed
        assertEquals(Optional.empty(), UnitHints.answer(new Mass(252, Mass.Unit.kg), MASS));
    }

    @Test
    public void testAnswerOfAnotherKind() {
        String hint = UnitHints.answer(MASS.multiply(SPEED), new Force(210, Force.Unit.N)).orElseThrow();
        assertTrue(hint.startsWith("This is a momentum (kg·m/s), and not a force"), hint);
    }

    private static Optional<String> times(double times) {
        return UnitHints.answer(new Speed(3 * times, Speed.Unit.m_s), SPEED);
    }

    private static <Q extends Quantity<Q>> String wrong(Quantity<?> quantity, Class<Q> type) {
        return assertThrows(IllegalArgumentException.class, () -> UnitHints.as(quantity, type)).getMessage();
    }
}
