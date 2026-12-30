package jquanta.units;

import org.djunits.quantity.def.Quantity;
import org.djunits.unit.UnitInterface;
import org.djunits.unit.Unitless;
import org.djunits.unit.Units;

import java.text.Normalizer;
import java.util.Collection;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiPredicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/// Finds a unit of DJUnits, also if a file writes it in another way. `Units.resolve` of DJUnits knows only its own short name of
/// a unit, such as degC, and also the one in the language of your computer. This looks at all registered units instead, so it
/// is the same everywhere, and it also finds units that a program adds.
final class UnitNames {

    /// Names in data files that don't follow from the names in DJUnits.
    private static final Map<String, String> OTHER_NAMES = Map.ofEntries(
            Map.entry("Length.feet", "ft"), Map.entry("Length.inches", "in"),
            Map.entry("Speed.mph", "mi/h"), Map.entry("Speed.kph", "km/h"), Map.entry("Speed.kn", "kt"),
            Map.entry("Speed.kts", "kt"),
            Map.entry("Duration.d", "day"), Map.entry("Duration.hr", "h"), Map.entry("Duration.sec", "s"),
            Map.entry("Volume.l", "L"), Map.entry("Volume.mL", "cm3"), Map.entry("Volume.ml", "cm3"));

    /// One part of a unit with powers, such as the s-1 in m s-1.
    private static final Pattern POWER = Pattern.compile("([^\\d-]+)(-?)(\\d*)");

    private UnitNames() {
    }

    static <Q extends Quantity<Q>> UnitInterface<Q> find(String text, Class<Q> type) {
        Class<?> unitClass = unitClass(type);
        // The name of the class, such as Length.Unit, without its last part. DJUnits also uses it as the key
        String quantity = Units.unitClassName(unitClass).replaceFirst("\\.Unit$", "");
        Collection<UnitInterface<?>> units = Units.registeredUnits().get(quantity).values();
        String name = text.strip();
        if (name.isEmpty() && !Unitless.class.equals(unitClass)) {
            throw new IllegalArgumentException("There is no unit. A " + type.getSimpleName() + " needs one, such as "
                    + example(type).getDisplayUnit().getStoredTextualAbbreviation() + ".");
        }
        String simple = simple(name);
        String other = OTHER_NAMES.getOrDefault(quantity + "." + simple, simple);
        // Every unit of this map belongs to Q, because the map has one entry for each quantity
        @SuppressWarnings("unchecked")
        UnitInterface<Q> unit = (UnitInterface<Q>) first(units, name, UnitNames::hasExactName)
                .or(() -> first(units, other, UnitNames::hasShortName))
                .or(() -> first(units, name, UnitNames::hasFullName))
                .orElseThrow(() -> unknown(name, type, first(units, other, UnitNames::hasOtherCapitals)));
        return unit;
    }

    private static Optional<UnitInterface<?>> first(Collection<UnitInterface<?>> units, String name,
            BiPredicate<UnitInterface<?>, String> hasName) {
        return units.stream().filter(unit -> hasName.test(unit, name)).findFirst();
    }

    private static boolean hasExactName(UnitInterface<?> unit, String name) {
        // The unit of a plain number is a space in DJUnits
        return unit.getStoredTextualAbbreviation().strip().equals(name);
    }

    private static boolean hasShortName(UnitInterface<?> unit, String name) {
        return simple(unit.getStoredTextualAbbreviation()).equals(name)
                || simple(unit.getStoredDisplayAbbreviation()).equals(name);
    }

    private static boolean hasOtherCapitals(UnitInterface<?> unit, String name) {
        return simple(unit.getStoredTextualAbbreviation()).equalsIgnoreCase(name);
    }

    /// For one or more: both square kilometer and square kilometers.
    private static boolean hasFullName(UnitInterface<?> unit, String name) {
        return withoutPlural(unit.getStoredName()).equals(withoutPlural(name));
    }

    private static String withoutPlural(String name) {
        return name.toLowerCase(Locale.ROOT).replaceAll("s\\b", "");
    }

    private static IllegalArgumentException unknown(String name, Class<?> type, Optional<UnitInterface<?>> almost) {
        return new IllegalArgumentException("\"" + name + "\" is not a unit of " + type.getSimpleName() + " that JQuanta knows."
                + almost.map(unit -> " Do you mean " + unit.getStoredTextualAbbreviation() + "?").orElse(""));
    }

    /// The same text for all ways to write a unit: km², km^2 and km**2 become km2, and m s-1 becomes m/s.
    private static String simple(String name) {
        // NFKC gives one sign for the two signs of micro and of ohm, and makes ² a plain 2
        String plain = Normalizer.normalize(name, Normalizer.Form.NFKC).replace('\u2212', '-').replace("**", "")
                .replace("^", "");
        String[] parts = plain.split("[\\s·⋅*]+");
        if (parts.length < 2) {
            return plain;
        }
        StringBuilder top = new StringBuilder();
        String bottom = "";
        for (String part : parts) {
            Matcher power = POWER.matcher(part);
            if (!power.matches() || power.group(2).isEmpty()) {
                top.append(top.isEmpty() ? "" : ".").append(part);
            } else if (bottom.isEmpty()) {
                bottom = "/" + power.group(1) + (power.group(3).equals("1") ? "" : power.group(3));
            } else {
                // Two parts below the line: DJUnits has no such units, so leave it as it is
                return plain;
            }
        }
        return top + bottom;
    }

    private static Class<?> unitClass(Class<? extends Quantity<?>> type) {
        return example(type).getDisplayUnit().getClass();
    }

    /// Every quantity of DJUnits has a constant ZERO. Reading it also makes sure that all its units are registered.
    private static Quantity<?> example(Class<? extends Quantity<?>> type) {
        try {
            return (Quantity<?>) type.getField("ZERO").get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException(type.getSimpleName() + " has no constant ZERO, so JQuanta can't find its units.", e);
        }
    }
}
