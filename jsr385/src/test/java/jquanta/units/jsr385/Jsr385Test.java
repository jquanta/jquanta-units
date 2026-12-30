package jquanta.units.jsr385;

import org.djunits.quantity.Angle;
import org.djunits.quantity.Energy;
import org.djunits.quantity.Frequency;
import org.djunits.quantity.Length;
import org.djunits.quantity.Speed;
import org.djunits.quantity.Temperature;
import org.djunits.quantity.TemperatureDifference;
import org.djunits.quantity.Torque;
import org.djunits.quantity.def.Quantity;
import org.djunits.unit.UnitInterface;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import tech.units.indriya.quantity.Quantities;
import tech.units.indriya.unit.Units;

import javax.measure.Quantity.Scale;
import javax.measure.Unit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class Jsr385Test {

    /// Every kind that the bridge knows, there and back, with the unit that the standard has for it.
    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void testEveryKindThereAndBack() throws ReflectiveOperationException {
        assertEquals(19, Jsr385.PAIRS.size());
        for (Jsr385.Pair pair : Jsr385.PAIRS) {
            Quantity<?> zero = (Quantity<?>) pair.djunits().getField("ZERO").get(null);
            UnitInterface unit = zero.getDisplayUnit();
            Quantity<?> number = unit.ofSi(12.5, unit);
            javax.measure.Quantity<?> standard = Jsr385.toStandard(number, pair.standard());
            assertEquals(12.5, standard.getValue().doubleValue(), 1e-12);
            // The standard itself says which unit belongs to this class
            assertEquals(Units.getInstance().getUnit(pair.standard()), standard.getUnit(), pair.standard().getName());
            assertEquals(12.5, Jsr385.fromStandard(standard, (Class) pair.djunits()).si(), 1e-12);
        }
    }

    @Test
    public void testOtherUnits() {
        assertEquals(25, Jsr385.fromStandard(Quantities.getQuantity(90, Units.KILOMETRE_PER_HOUR), Speed.class).si(), 1e-9);
        assertEquals(5000, Jsr385.toStandard(new Length(5, Length.Unit.km), javax.measure.quantity.Length.class)
                .to(Units.METRE).getValue().doubleValue(), 1e-9);
        assertEquals(0.5, Jsr385.fromStandard(Quantities.getQuantity(30, Units.MINUTE.inverse()), Frequency.class).si(), 1e-9);
        Unit<?> degree = Units.RADIAN.multiply(Math.PI / 180);
        assertEquals(Math.PI, Jsr385.fromStandard(Quantities.getQuantity(180, degree), Angle.class).si(), 1e-9);
    }

    @Test
    public void testTemperature() {
        assertEquals(293.15, Jsr385.temperatureFromStandard(Quantities.getQuantity(20, Units.CELSIUS)).si(), 1e-9);
        var standard = Jsr385.toStandard(
                new Temperature(new TemperatureDifference(20, Temperature.Unit.degC), Temperature.Reference.CELSIUS));
        assertEquals(293.15, standard.getValue().doubleValue(), 1e-9);
        assertEquals(20, standard.to(Units.CELSIUS).getValue().doubleValue(), 1e-9);
    }

    @Test
    public void testTemperatureDifference() {
        var fiveMore = Quantities.getQuantity(5, Units.CELSIUS, Scale.RELATIVE);
        assertEquals(5, Jsr385.fromStandard(fiveMore, TemperatureDifference.class).si(), 1e-9);
        // The two are not the same: a step of 5 degrees, or a cold day of 5 degrees
        message(() -> Jsr385.temperatureFromStandard(fiveMore));
        message(() -> Jsr385.fromStandard(Quantities.getQuantity(5, Units.CELSIUS), TemperatureDifference.class));
    }

    @Test
    public void testUnknownIsAnError() {
        assertEquals("90 kg doesn't have a unit of Speed, such as m/s.",
                message(() -> Jsr385.fromStandard(Quantities.getQuantity(90, Units.KILOGRAM), Speed.class)));
        assertEquals("The bridge doesn't know how to go between Torque of DJUnits and javax.measure.quantity.Energy.",
                message(() -> Jsr385.toStandard(new Torque(3, Torque.Unit.Nm), javax.measure.quantity.Energy.class)));
        message(() -> Jsr385.fromStandard(Quantities.getQuantity(3, Units.JOULE), Torque.class));
        message(() -> Jsr385.toStandard(new Energy(3, Energy.Unit.J), javax.measure.quantity.Power.class));
    }

    /// For the standard these are all 1/s, or no unit at all. But 1 Hz is 2π rad/s.
    @Test
    public void testSameDimensionIsNotEnough() {
        message(() -> Jsr385.fromStandard(Quantities.getQuantity(3, Units.RADIAN.divide(Units.SECOND)), Frequency.class));
        message(() -> Jsr385.fromStandard(Quantities.getQuantity(3, Units.BECQUEREL), Frequency.class));
        message(() -> Jsr385.fromStandard(Quantities.getQuantity(50, Units.PERCENT), Angle.class));
    }

    private static String message(Executable code) {
        return assertThrows(IllegalArgumentException.class, code).getMessage();
    }
}
