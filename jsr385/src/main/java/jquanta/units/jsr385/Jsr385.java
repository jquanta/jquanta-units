package jquanta.units.jsr385;

import org.djunits.quantity.def.Quantity;
import org.djunits.unit.UnitInterface;
import tech.units.indriya.quantity.Quantities;
import tech.units.indriya.unit.Units;

import javax.measure.Quantity.Scale;
import javax.measure.Unit;
import java.util.List;

/// Changes a quantity of DJUnits into one of JSR 385, and back.
///
/// ```java
/// var height = Jsr385.toStandard(new Length(8849, Length.Unit.m), javax.measure.quantity.Length.class);
/// Length same = Jsr385.fromStandard(height, Length.class);
/// ```
///
/// Both have a class `Length`, so you write one of the two with its package in front of it. What comes out is always in the SI
/// unit, such as meters. If a kind of quantity is not in both libraries, you get an error, and never a number without its unit.
public final class Jsr385 {

    /// The same kind of quantity in both libraries, and its SI unit in the standard. The number in that unit is the same.
    record Pair<S extends javax.measure.Quantity<S>>(Class<? extends Quantity<?>> djunits, Class<S> standard, Unit<S> unit) {
    }

    static final List<Pair<?>> PAIRS = List.of(
            new Pair<>(org.djunits.quantity.Length.class, javax.measure.quantity.Length.class, Units.METRE),
            new Pair<>(org.djunits.quantity.Duration.class, javax.measure.quantity.Time.class, Units.SECOND),
            new Pair<>(org.djunits.quantity.Mass.class, javax.measure.quantity.Mass.class, Units.KILOGRAM),
            new Pair<>(org.djunits.quantity.Speed.class, javax.measure.quantity.Speed.class, Units.METRE_PER_SECOND),
            new Pair<>(org.djunits.quantity.Acceleration.class, javax.measure.quantity.Acceleration.class,
                    Units.METRE_PER_SQUARE_SECOND),
            new Pair<>(org.djunits.quantity.Area.class, javax.measure.quantity.Area.class, Units.SQUARE_METRE),
            new Pair<>(org.djunits.quantity.Volume.class, javax.measure.quantity.Volume.class, Units.CUBIC_METRE),
            new Pair<>(org.djunits.quantity.Angle.class, javax.measure.quantity.Angle.class, Units.RADIAN),
            new Pair<>(org.djunits.quantity.Force.class, javax.measure.quantity.Force.class, Units.NEWTON),
            new Pair<>(org.djunits.quantity.Energy.class, javax.measure.quantity.Energy.class, Units.JOULE),
            new Pair<>(org.djunits.quantity.Power.class, javax.measure.quantity.Power.class, Units.WATT),
            new Pair<>(org.djunits.quantity.Pressure.class, javax.measure.quantity.Pressure.class, Units.PASCAL),
            new Pair<>(org.djunits.quantity.Frequency.class, javax.measure.quantity.Frequency.class, Units.HERTZ),
            new Pair<>(org.djunits.quantity.AmountOfSubstance.class, javax.measure.quantity.AmountOfSubstance.class, Units.MOLE),
            new Pair<>(org.djunits.quantity.ElectricCurrent.class, javax.measure.quantity.ElectricCurrent.class, Units.AMPERE),
            new Pair<>(org.djunits.quantity.ElectricCharge.class, javax.measure.quantity.ElectricCharge.class, Units.COULOMB),
            new Pair<>(org.djunits.quantity.ElectricPotential.class, javax.measure.quantity.ElectricPotential.class, Units.VOLT),
            new Pair<>(org.djunits.quantity.ElectricalResistance.class, javax.measure.quantity.ElectricResistance.class, Units.OHM),
            new Pair<>(org.djunits.quantity.TemperatureDifference.class, javax.measure.quantity.Temperature.class, Units.KELVIN));

    /// The standard doesn't count a radian as a unit, so for it 1 rad/s and 1 Hz are the same. But they differ by 2π, so for these
    /// units it isn't enough to look at the dimensions.
    private static final List<Unit<?>> SAME_DIMENSION = List.of(Units.RADIAN, Units.HERTZ);

    private Jsr385() {
    }

    /// From DJUnits to the standard.
    ///
    /// @param quantity such as a `Length` of DJUnits
    /// @param type the same kind of quantity in the standard, such as `javax.measure.quantity.Length.class`
    /// @throws IllegalArgumentException if these two are not the same kind of quantity, or if the bridge doesn't know this kind
    public static <S extends javax.measure.Quantity<S>> javax.measure.Quantity<S> toStandard(Quantity<?> quantity,
            Class<S> type) {
        for (Pair<?> pair : PAIRS) {
            if (pair.djunits() == quantity.getClass() && pair.standard() == type) {
                // Only a difference between temperatures is relative: 5 °C more is 5 K more, and not 278.15 K
                boolean difference = quantity instanceof org.djunits.quantity.TemperatureDifference;
                return Quantities.getQuantity(quantity.si(), pair.unit().asType(type),
                        difference ? Scale.RELATIVE : Scale.ABSOLUTE);
            }
        }
        throw unknown(quantity.getClass(), type.getName());
    }

    /// A temperature from DJUnits to the standard, such as 20 °C. What comes out is in kelvin.
    public static javax.measure.Quantity<javax.measure.quantity.Temperature> toStandard(org.djunits.quantity.Temperature temperature) {
        double kelvin = temperature.relativeTo(org.djunits.quantity.Temperature.Reference.KELVIN).si();
        return Quantities.getQuantity(kelvin, Units.KELVIN, Scale.ABSOLUTE);
    }

    /// From the standard to DJUnits.
    ///
    /// @param quantity a quantity of the standard, in any unit
    /// @param type what it should be in DJUnits, such as `Length.class`
    /// @throws IllegalArgumentException if it has the unit of another kind of quantity, or if the bridge doesn't know this kind
    public static <Q extends Quantity<Q>> Q fromStandard(javax.measure.Quantity<?> quantity, Class<Q> type) {
        for (Pair<?> pair : PAIRS) {
            if (pair.djunits() == type) {
                if (type == org.djunits.quantity.TemperatureDifference.class && quantity.getScale() != Scale.RELATIVE) {
                    throw new IllegalArgumentException(quantity + " is a temperature, and not a difference."
                            + " Use temperatureFromStandard.");
                }
                return ofSi(type, inUnit(quantity, pair));
            }
        }
        throw unknown(type, "the standard");
    }

    /// A temperature from the standard to DJUnits. What comes out is in kelvin.
    ///
    /// @throws IllegalArgumentException if it is only a difference between two temperatures, or colder than the absolute zero
    public static org.djunits.quantity.Temperature temperatureFromStandard(
            javax.measure.Quantity<javax.measure.quantity.Temperature> temperature) {
        if (temperature.getScale() == Scale.RELATIVE) {
            throw new IllegalArgumentException(temperature
                    + " is a difference between two temperatures. Use fromStandard with TemperatureDifference.class.");
        }
        return org.djunits.quantity.Temperature.ofSi(temperature.to(Units.KELVIN).getValue().doubleValue());
    }

    private static <S extends javax.measure.Quantity<S>> double inUnit(javax.measure.Quantity<?> quantity, Pair<S> pair) {
        Unit<?> unit = quantity.getUnit();
        if (!unit.isCompatible(pair.unit()) || SAME_DIMENSION.contains(pair.unit()) && !sameSystemUnit(unit, pair.unit())) {
            throw new IllegalArgumentException(quantity + " doesn't have a unit of " + pair.djunits().getSimpleName() + ", such as "
                    + pair.unit() + ".");
        }
        return quantity.asType(pair.standard()).to(pair.unit()).getValue().doubleValue();
    }

    private static boolean sameSystemUnit(Unit<?> unit, Unit<?> wanted) {
        Unit<?> system = unit.getSystemUnit();
        return system.equals(wanted) || wanted == Units.HERTZ && system.equals(Units.SECOND.inverse());
    }

    private static <Q extends Quantity<Q>> Q ofSi(Class<Q> type, double si) {
        try {
            // Every quantity of DJUnits has this constant
            UnitInterface<Q> unit = type.cast(type.getField("ZERO").get(null)).getDisplayUnit();
            return unit.ofSi(si, unit);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static IllegalArgumentException unknown(Class<?> djunits, String standard) {
        return new IllegalArgumentException("The bridge doesn't know how to go between " + djunits.getSimpleName()
                + " of DJUnits and " + standard + ".");
    }
}
