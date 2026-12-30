package jquanta.units;

import org.djunits.quantity.SIQuantity;
import org.djunits.quantity.Speed;
import org.djunits.quantity.def.Quantity;
import org.djunits.unit.UnitInterface;
import org.djunits.unit.si.SIUnit;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/// Explains in plain words what is wrong with the units of a calculation, and what you could try.
///
/// Often, Java finds a mistake with units before your program runs. But if you multiply two quantities, DJUnits doesn't always know
/// what comes out. Then you say it yourself, and this checks it:
///
/// ```java
/// Force force = UnitHints.as(mass.multiply(speed), Force.class);
/// // This is a momentum (kg·m/s), and not a force (kg·m/s²). Try to divide it by a duration.
/// ```
///
/// A hint is only a guess: it looks at the units and at the size of the number, and not at your program.
public final class UnitHints {

    /// How far a number can be from a well-known factor. Students often round.
    private static final double CLOSE = 0.002;

    private record Factor(double times, String hint) {
    }

    private static final List<Factor> FACTORS = List.of(
            new Factor(1000, "Did you mix up a unit with and without kilo or milli, such as km and m?"),
            new Factor(1e6, "Did you mix up two units, such as km² and m², or forget kilo or milli twice?"),
            new Factor(100, "Did you mix up cm and m, or forget the percent?"),
            new Factor(60, "Did you mix up minutes with seconds, or hours with minutes?"),
            new Factor(3600, "Did you mix up hours and seconds?"),
            new Factor(180 / Math.PI, "Did you mix up degrees and radians?"),
            new Factor(9.81, "Did you forget the 9.81 m/s² of gravity, or use it once too often?"),
            new Factor(2, "Is there a 1/2 in the formula, or did you mix up radius and diameter?"),
            new Factor(4, "Did you mix up radius and diameter? Their squares are 4 times as large or small."));

    private UnitHints() {
    }

    /// Makes a quantity of the type that you expect, just like `as` in DJUnits, but with an error that explains.
    ///
    /// @param quantity what you calculated, such as `mass.multiply(acceleration)`
    /// @param type what it should be, such as `Force.class`
    /// @throws IllegalArgumentException if it has other units. The message says what it is, and what you could try
    public static <Q extends Quantity<Q>> Q as(Quantity<?> quantity, Class<Q> type) {
        if (!quantity.siUnit().equals(Kinds.siUnit(type))) {
            throw new IllegalArgumentException(otherKind(quantity, type, Kinds.siUnit(type)));
        }
        @SuppressWarnings("unchecked")
        UnitInterface<Q> unit = ((Q) UnitNames.example(type)).getDisplayUnit();
        return unit.ofSi(quantity.si(), unit);
    }

    /// Explains why you can't add two quantities, or subtract them. It is empty if you can.
    public static Optional<String> adding(Quantity<?> one, Quantity<?> other) {
        if (one.siUnit().equals(other.siUnit())) {
            return Optional.empty();
        }
        String text = "You can't add or subtract " + describe(one) + " and " + describe(other)
                + ": only quantities of the same kind.";
        Optional<String> divided = Kinds.withUnit(one.siUnit().minus(other.siUnit()))
                .map(kind -> "divide them, you get " + Kinds.name(kind));
        Optional<String> multiplied = Kinds.withUnit(one.siUnit().plus(other.siUnit()))
                .map(kind -> "multiply them, you get " + Kinds.name(kind));
        return Optional.of(text + divided.or(() -> multiplied).map(idea -> " If you " + idea + ".").orElse(""));
    }

    /// Looks at a wrong answer, and tells what could have happened: another kind of quantity, a minus sign, or a number that is
    /// exactly 1000 or 3.6 times too large. It is empty if the answer is right, or if there is nothing to say about it. It never
    /// tells the right answer.
    ///
    /// @param answer what the student calculated
    /// @param expected the right answer
    public static Optional<String> answer(Quantity<?> answer, Quantity<?> expected) {
        if (!answer.siUnit().equals(expected.siUnit())) {
            return Optional.of(otherKind(answer, expected.getClass(), expected.siUnit()));
        }
        double times = answer.si() / expected.si();
        if (!Double.isFinite(times) || times == 0 || close(times, 1)) {
            return Optional.empty();
        }
        if (close(times, -1)) {
            return Optional.of("The number is right, but the minus sign is not.");
        }
        if (expected instanceof Speed && (close(times, 3.6) || close(1 / times, 3.6))) {
            return Optional.of(size(times, 3.6) + "Did you mix up km/h and m/s?");
        }
        return FACTORS.stream().filter(factor -> close(times, factor.times()) || close(1 / times, factor.times())).findFirst()
                .map(factor -> size(times, factor.times()) + factor.hint());
    }

    private static String size(double times, double factor) {
        // Three digits, and no zeros at the end: 57.3, but also 1000
        String number = BigDecimal.valueOf(factor).round(new MathContext(3)).stripTrailingZeros().toPlainString();
        return "Your answer is about " + number + " times too " + (times > 1 ? "large. " : "small. ");
    }

    private static boolean close(double value, double wanted) {
        return Math.abs(value - wanted) <= CLOSE * Math.abs(wanted);
    }

    private static String otherKind(Quantity<?> quantity, Class<?> type, SIUnit wanted) {
        return "This is " + describe(quantity) + ", and not " + Kinds.name(type) + " (" + Kinds.text(wanted) + ")."
                + whatToTry(quantity.siUnit(), wanted);
    }

    /// Such as: a momentum (kg·m/s). If the kind has no well-known name, only: something in m²/s².
    private static String describe(Quantity<?> quantity) {
        SIUnit unit = quantity.siUnit();
        if (Arrays.stream(unit.siDimensions()).allMatch(power -> power == 0)) {
            return "a number without a unit";
        }
        return (quantity instanceof SIQuantity ? Kinds.withUnit(unit) : Optional.<Class<?>>of(quantity.getClass()))
                .map(kind -> Kinds.name(kind) + " (" + Kinds.text(unit) + ")").orElse("something in " + Kinds.text(unit));
    }

    private static String whatToTry(SIUnit unit, SIUnit wanted) {
        SIUnit missing = wanted.minus(unit);
        if (unit.equals(wanted.invert())) {
            return " Did you divide the wrong way around?";
        }
        for (Class<? extends Quantity<?>> kind : Kinds.KNOWN) {
            SIUnit one = Kinds.siUnit(kind);
            if (one.equals(missing)) {
                return " Try to multiply it by " + Kinds.name(kind) + ".";
            }
            if (one.equals(missing.invert())) {
                return " Try to divide it by " + Kinds.name(kind) + ".";
            }
        }
        for (Class<? extends Quantity<?>> kind : Kinds.KNOWN) {
            SIUnit twice = Kinds.siUnit(kind).pow(2);
            if (twice.equals(missing)) {
                return " Try to multiply it twice by " + Kinds.name(kind) + ".";
            }
            if (twice.equals(missing.invert())) {
                return " Try to divide it twice by " + Kinds.name(kind) + ".";
            }
        }
        return "";
    }
}
