package jquanta.units;

import org.djunits.quantity.def.Quantity;
import org.djunits.unit.UnitInterface;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/// Quantities in two or more units together, such as 1 h 30 min or 5 ft 11 in.
///
/// ```java
/// Duration film = MixedUnits.read("1 h 30 min", Duration.class);
/// MixedUnits.text(film, Duration.Unit.h, Duration.Unit.min);        // "1 h 30 min"
/// ```
///
/// The quantity itself is a normal one of DJUnits: 1 h 30 min is just a `Duration` of 1.5 hours.
public final class MixedUnits {

    /// One number and its unit. The unit has no digits, because no quantity that people write like this needs them.
    private static final Pattern PART = Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*([^\\d\\s,]+)\\s*");
    /// Above this, a double doesn't know every whole number anymore.
    private static final double LARGEST = 1L << 53;
    private static final double ALMOST_WHOLE = 1e-9;

    private MixedUnits() {
    }

    /// Reads a quantity in one or more units, such as "1 h 30 min", "1h30min", "5 ft 11 in" or "5' 11\"". It gets the first unit.
    ///
    /// Every unit has to be smaller than the one before it, and only the last number can have decimals. So "30 min 1 h" and "1.5 h
    /// 30 min" are errors: probably, something went wrong there.
    ///
    /// @param text the numbers, each with its unit. A minus sign at the start counts for all of them
    /// @param type what it should be, such as `Duration.class`
    /// @throws IllegalArgumentException if the text isn't like that, or if a unit is not a unit of this type
    public static <Q extends Quantity<Q>> Q read(String text, Class<Q> type) {
        // Real signs for feet and inches, or minutes and seconds, become the ones on a keyboard
        String clean = text.strip().replace('\u2212', '-').replace('\u2032', '\'').replace('\u2033', '"');
        boolean negative = clean.startsWith("-");
        Matcher part = PART.matcher(negative ? clean.substring(1).strip() : clean);
        UnitInterface<Q> first = null;
        UnitInterface<Q> before = null;
        double sum = 0;
        int end = 0;
        boolean decimals = false;
        while (part.lookingAt()) {
            UnitInterface<Q> unit = UnitNames.find(part.group(2), type);
            if (decimals) {
                throw new IllegalArgumentException("In \"" + text + "\", only the last number can have decimals.");
            }
            if (before != null && size(unit) >= size(before)) {
                throw new IllegalArgumentException("In \"" + text + "\", " + unit.getStoredDisplayAbbreviation()
                        + " is not smaller than " + before.getStoredDisplayAbbreviation() + ". Start with the largest unit.");
            }
            decimals = part.group(1).contains(".");
            sum += unit.getScale().toIdentityScale(Double.parseDouble(part.group(1)));
            first = first == null ? unit : first;
            before = unit;
            end = part.end();
            part.region(end, part.regionEnd());
        }
        if (first == null || end != part.regionEnd()) {
            throw new IllegalArgumentException("\"" + text + "\" is not a row of numbers with units, such as 1 h 30 min.");
        }
        return first.ofSi(negative ? -sum : sum, first);
    }

    /// Writes a quantity in two or more units, such as "1 h 30 min". The last number is rounded to a whole one, so 89.7 minutes is
    /// "1 h 30 min", and never "1 h 29 min 60 s". Units at the start that would be 0 are left out: 45 minutes is "45 min".
    ///
    /// @param large the largest unit
    /// @param smaller the other units, each one smaller than the one before it
    /// @throws IllegalArgumentException if the units are not in this order, if one doesn't fit a whole number of times in the one
    /// before it, or if the number is infinite, too large or not a number
    @SafeVarargs
    public static <Q extends Quantity<Q>> String text(Quantity<Q> quantity, UnitInterface<Q> large, UnitInterface<Q>... smaller) {
        List<UnitInterface<Q>> units = new ArrayList<>(List.of(smaller));
        units.addFirst(large);
        UnitInterface<Q> last = units.getLast();
        double exact = quantity.getInUnit(last);
        if (!(Math.abs(exact) < LARGEST)) {
            throw new IllegalArgumentException(exact + " " + last.getStoredDisplayAbbreviation()
                    + " can't be written in whole numbers.");
        }
        long left = Math.round(Math.abs(exact));
        StringBuilder text = new StringBuilder(exact < 0 && left > 0 ? "-" : "");
        boolean started = false;
        for (int i = 0; i < units.size(); i++) {
            UnitInterface<Q> unit = units.get(i);
            if (i > 0) {
                times(units.get(i - 1), unit);
            }
            long inLast = unit == last ? 1 : times(unit, last);
            long number = left / inLast;
            left %= inLast;
            if (number > 0 || started || unit == last) {
                text.append(started ? " " : "").append(number).append(' ').append(unit.getStoredDisplayAbbreviation());
                started = true;
            }
        }
        return text.toString();
    }

    /// How many times the small unit fits in the large one, such as 60 minutes in an hour.
    private static <Q extends Quantity<Q>> long times(UnitInterface<Q> large, UnitInterface<Q> small) {
        double times = size(large) / size(small);
        long whole = Math.round(times);
        if (whole < 2 || Math.abs(times - whole) > ALMOST_WHOLE * times) {
            throw new IllegalArgumentException(large.getStoredDisplayAbbreviation() + " and " + small.getStoredDisplayAbbreviation()
                    + " don't go together: the first one has to be 2, 3, 4 or any other whole number of times as large.");
        }
        return whole;
    }

    private static double size(UnitInterface<?> unit) {
        return unit.getScale().toIdentityScale(1);
    }
}
