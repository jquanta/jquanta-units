package jquanta.units;

import org.djunits.quantity.Duration;
import org.djunits.quantity.Length;
import org.djunits.quantity.Speed;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/// The parts of [MixedUnits] and [Pace] that are not in the reference cases.
public class MixedUnitsTest {

    @Test
    public void testThereAndBack() {
        for (int seconds = 1; seconds < 100_000; seconds += 7) {
            Duration time = new Duration(seconds, Duration.Unit.s);
            String text = MixedUnits.text(time, Duration.Unit.day, Duration.Unit.h, Duration.Unit.min, Duration.Unit.s);
            assertEquals(seconds, MixedUnits.read(text, Duration.class).si(), 1e-9, text);
        }
    }

    @Test
    public void testPaceThereAndBack() {
        for (int seconds = 100; seconds < 1000; seconds++) {
            String text = "%d:%02d min/km".formatted(seconds / 60, seconds % 60);
            assertEquals(text, Pace.text(Pace.read(text)));
        }
    }

    @Test
    public void testUnitsThatDontGoTogether() {
        Length length = new Length(5, Length.Unit.km);
        assertEquals("mi and km don't go together: the first one has to be 2, 3, 4 or any other whole number of times as large.",
                message(() -> MixedUnits.text(length, Length.Unit.mi, Length.Unit.km)));
        message(() -> MixedUnits.text(length, Length.Unit.m, Length.Unit.km));
        message(() -> MixedUnits.text(length, Length.Unit.m, Length.Unit.m));
    }

    @Test
    public void testNumbersThatCantBeWritten() {
        for (double number : new double[] {Double.NaN, Double.POSITIVE_INFINITY, 1e300}) {
            message(() -> MixedUnits.text(new Duration(number, Duration.Unit.s), Duration.Unit.min, Duration.Unit.s));
        }
        for (double number : new double[] {Double.NaN, Double.POSITIVE_INFINITY, 0, -3}) {
            message(() -> Pace.text(new Speed(number, Speed.Unit.m_s)));
        }
    }

    private static String message(Executable code) {
        return assertThrows(IllegalArgumentException.class, code).getMessage();
    }
}
