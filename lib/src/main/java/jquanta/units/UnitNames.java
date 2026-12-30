package jquanta.units;

import org.djunits.quantity.TemperatureDifference;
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
            Map.entry("Length.'", "ft"), Map.entry("Length.\"", "in"),
            Map.entry("Speed.mph", "mi/h"), Map.entry("Speed.kph", "km/h"), Map.entry("Speed.kn", "kt"),
            Map.entry("Speed.kts", "kt"),
            Map.entry("Duration.d", "day"), Map.entry("Duration.hr", "h"), Map.entry("Duration.sec", "s"),
            Map.entry("Volume.l", "L"), Map.entry("Volume.mL", "cm3"), Map.entry("Volume.ml", "cm3"));

    /// One part of a unit with powers, such as the s-1 in m s-1.
    private static final Pattern POWER = Pattern.compile("([^\\d-]+)(-?)(\\d*)");

    private UnitNames() {
    }

    static <Q extends Quantity<Q>> UnitInterface<Q> find(String text, Class<Q> type) {
        String name = text.strip();
        if (name.isEmpty() && !Unitless.class.equals(example(type).getDisplayUnit().getClass())) {
            throw new IllegalArgumentException("There is no unit. A " + type.getSimpleName() + " needs one, such as "
                    + example(type).getDisplayUnit().getStoredTextualAbbreviation() + ".");
        }
        // Every unit that search finds belongs to Q, because DJUnits has one list for each quantity
        @SuppressWarnings("unchecked")
        UnitInterface<Q> unit = (UnitInterface<Q>) search(name, type).orElseThrow(() -> unknown(name, type));
        return unit;
    }

    private static Optional<UnitInterface<?>> search(String name, Class<? extends Quantity<?>> type) {
        Collection<UnitInterface<?>> units = units(type);
        String other = otherName(name, type);
        return first(units, name, UnitNames::hasExactName).or(() -> first(units, other, UnitNames::hasShortName))
                .or(() -> first(units, name, UnitNames::hasFullName));
    }

    private static Collection<UnitInterface<?>> units(Class<? extends Quantity<?>> type) {
        // First the key: that also makes DJUnits register the units of this type
        String key = key(type);
        return Units.registeredUnits().get(key).values();
    }

    private static String otherName(String name, Class<? extends Quantity<?>> type) {
        String simple = simple(name);
        return OTHER_NAMES.getOrDefault(key(type) + "." + simple, simple);
    }

    /// The name of the class, such as Length.Unit, without its last part. DJUnits also uses it as the key.
    private static String key(Class<? extends Quantity<?>> type) {
        return Units.unitClassName(example(type).getDisplayUnit().getClass()).replaceFirst("\\.Unit$", "");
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

    private static IllegalArgumentException unknown(String name, Class<? extends Quantity<?>> type) {
        boolean temperature = type == TemperatureDifference.class;
        String wanted = shown(type);
        String message = first(units(type), otherName(name, type), UnitNames::hasOtherCapitals)
                // C is a coulomb and F is a farad, but in the header of a file they are often degrees
                .or(() -> temperature ? first(units(type), "deg" + name, UnitNames::hasOtherCapitals) : Optional.empty())
                .map(unit -> "is not a unit of " + wanted + " that JQuanta knows. Do you mean "
                        + unit.getStoredTextualAbbreviation() + "?")
                .or(() -> Kinds.KNOWN.stream().filter(kind -> search(name, kind).isPresent()).findFirst()
                        .map(kind -> "is a unit of " + shown(kind) + ", and not of " + wanted + "."))
                .orElse("is not a unit of " + wanted + " that JQuanta knows.");
        return new IllegalArgumentException("\"" + name + "\" " + message);
    }

    /// Everybody says temperature, also if DJUnits wants to know that it is a difference.
    private static String shown(Class<?> type) {
        return type == TemperatureDifference.class ? "Temperature" : type.getSimpleName();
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

    /// Every quantity of DJUnits has a constant ZERO. Reading it also makes sure that all its units are registered.
    static Quantity<?> example(Class<? extends Quantity<?>> type) {
        try {
            return (Quantity<?>) type.getField("ZERO").get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException(type.getSimpleName() + " has no constant ZERO, so JQuanta can't find its units.", e);
        }
    }
}
