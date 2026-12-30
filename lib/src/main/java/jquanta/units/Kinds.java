package jquanta.units;

import org.djunits.quantity.Acceleration;
import org.djunits.quantity.AmountOfSubstance;
import org.djunits.quantity.Angle;
import org.djunits.quantity.AngularVelocity;
import org.djunits.quantity.Area;
import org.djunits.quantity.Density;
import org.djunits.quantity.Duration;
import org.djunits.quantity.ElectricCharge;
import org.djunits.quantity.ElectricCurrent;
import org.djunits.quantity.ElectricPotential;
import org.djunits.quantity.ElectricalResistance;
import org.djunits.quantity.Energy;
import org.djunits.quantity.FlowMass;
import org.djunits.quantity.FlowVolume;
import org.djunits.quantity.Force;
import org.djunits.quantity.Frequency;
import org.djunits.quantity.Length;
import org.djunits.quantity.Mass;
import org.djunits.quantity.Momentum;
import org.djunits.quantity.Power;
import org.djunits.quantity.Pressure;
import org.djunits.quantity.Speed;
import org.djunits.quantity.TemperatureDifference;
import org.djunits.quantity.Volume;
import org.djunits.quantity.def.Quantity;
import org.djunits.unit.si.SIUnit;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/// The quantities that students meet, the best known first. A hint uses the first one that fits. That is why the dose of
/// radiation is not here: it has the same unit as a speed times a speed.
final class Kinds {

    static final List<Class<? extends Quantity<?>>> KNOWN = List.of(Length.class, Duration.class, Mass.class, Speed.class, Area.class,
            Volume.class, Acceleration.class, Force.class, Energy.class, Power.class, Pressure.class, Density.class,
            TemperatureDifference.class, Frequency.class, Momentum.class, Angle.class, AngularVelocity.class, FlowVolume.class,
            FlowMass.class, AmountOfSubstance.class, ElectricCurrent.class, ElectricCharge.class, ElectricPotential.class,
            ElectricalResistance.class);

    private Kinds() {
    }

    static Optional<Class<? extends Quantity<?>>> withUnit(SIUnit unit) {
        return KNOWN.stream().filter(kind -> siUnit(kind).equals(unit)).findFirst();
    }

    static SIUnit siUnit(Class<? extends Quantity<?>> kind) {
        return UnitNames.example(kind).siUnit();
    }

    /// With "a" or "an" before it, and with a space in names of two words: an electric current.
    static String name(Class<?> kind) {
        String name = kind == TemperatureDifference.class ? "temperature"
                : kind.getSimpleName().replaceAll("(?<=[a-z])(?=[A-Z])", " ").toLowerCase(Locale.ROOT);
        return ("aeiou".indexOf(name.charAt(0)) >= 0 ? "an " : "a ") + name;
    }

    /// Such as kg·m/s².
    static String text(SIUnit unit) {
        String text = unit.format(true, "·", "", "");
        int line = text.indexOf('/');
        if (line >= 0 && text.indexOf('·', line) >= 0) {
            text = text.substring(0, line + 1) + "(" + text.substring(line + 1) + ")";
        }
        StringBuilder small = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            // The 1 at the start of 1/s stays large
            small.append(i > 0 && Character.isDigit(c) ? "⁰¹²³⁴⁵⁶⁷⁸⁹".charAt(c - '0') : c);
        }
        return small.isEmpty() ? "no unit" : small.toString();
    }
}
