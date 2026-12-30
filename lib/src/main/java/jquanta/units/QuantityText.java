package jquanta.units;

import org.djunits.quantity.Temperature;
import org.djunits.quantity.TemperatureDifference;
import org.djunits.quantity.def.Quantity;
import org.djunits.unit.UnitInterface;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/// Reads and writes a quantity as text, such as 2.54 cm or 90 km/h.
///
/// ```java
/// Length width = QuantityText.read("2.54 cm", Length.class);
/// Temperature tea = QuantityText.readTemperature("60 °C");
/// String text = QuantityText.write(width);       // "2.54 cm"
/// ```
///
/// It works the same on every computer. `Length.valueOf("2.54 cm")` of DJUnits follows the language of your computer, and
/// on a Dutch computer that is 254 cm: there, a dot is not a decimal sign. That is good for people who type a number, but not
/// for a file with data. Here, a number always has a decimal dot, and a unit always has its English name.
///
/// You can write a unit in the way that data files do: km², km^2 and km2 are the same, and so are m/s and m s-1, °C and
/// degC, and kt and knots. Capitals count: a mW is not a MW.
public final class QuantityText {

    private static final Pattern NUMBER_AND_UNIT =
            Pattern.compile("([+-]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][+-]?\\d+)?)(.*)", Pattern.DOTALL);
    /// A double knows 15 digits for sure. With more, 90 km/h could become 90.00000000000001 km/h.
    private static final MathContext DIGITS = new MathContext(15);
    /// Outside of these powers of ten, a number is written as 1.99E30.
    private static final int SMALLEST_PLAIN_POWER = -5;
    private static final int LARGEST_PLAIN_POWER = 14;

    private QuantityText() {
    }

    /// Reads a quantity, such as "2.54 cm".
    ///
    /// @param text a number and a unit, with or without a space between them
    /// @param type what it should be, such as `Length.class`
    /// @throws IllegalArgumentException if there is no number, or if the unit is missing or is not a unit of this type
    public static <Q extends Quantity<Q>> Q read(String text, Class<Q> type) {
        Parts parts = Parts.of(text);
        return quantity(parts.number(), unit(parts.unit(), type));
    }

    /// Reads a temperature, such as "20 °C", "68 °F" or "293.15 K". For a difference between two temperatures, use
    /// `read(text, TemperatureDifference.class)`.
    ///
    /// @throws IllegalArgumentException if there is no number, if the unit is missing or is not a unit of temperature, or if it is
    /// colder than the absolute zero
    public static Temperature readTemperature(String text) {
        Parts parts = Parts.of(text);
        return temperature(parts.number(), parts.unit());
    }

    /// Finds a unit, such as the one of "km/h". You can use it in `speed.getInUnit(unit)`.
    ///
    /// @param text the unit, without a number
    /// @param type what it is a unit of, such as `Speed.class`
    /// @throws IllegalArgumentException if it is not a unit of this type
    public static <Q extends Quantity<Q>> UnitInterface<Q> unit(String text, Class<Q> type) {
        return UnitNames.find(text, type);
    }

    /// Writes a quantity in its own unit, such as "2.54 cm". It has as many digits as it needs, up to 15, so you can save it in a
    /// file and read it again. For people, three digits are often better: use `Rounded` of JQuanta Common for that.
    public static <Q extends Quantity<Q>> String write(Quantity<Q> quantity) {
        return write(quantity, quantity.getDisplayUnit());
    }

    /// Writes a quantity in the unit that you choose, such as "25.4 mm".
    ///
    /// @throws IllegalArgumentException if the number is infinite, or not a number
    public static <Q extends Quantity<Q>> String write(Quantity<Q> quantity, UnitInterface<Q> unit) {
        // A number without a unit, such as 0.35, gets no space after it
        return (number(quantity.getInUnit(unit)) + " " + unit.getStoredTextualAbbreviation()).strip();
    }

    /// Writes a temperature in its own unit, such as "20 degC".
    public static String write(Temperature temperature) {
        return write(temperature, (Temperature.Unit) temperature.getDisplayUnit());
    }

    /// Writes a temperature in the unit that you choose. The unit also tells where it is counted from, so 20 °C in kelvin is
    /// "293.15 K".
    public static String write(Temperature temperature, Temperature.Unit unit) {
        double degrees = temperature.relativeTo(zero(unit)).getQuantity().getInUnit(unit);
        return number(degrees) + " " + unit.getStoredTextualAbbreviation();
    }

    static <Q extends Quantity<Q>> Q quantity(double number, UnitInterface<Q> unit) {
        return unit.ofSi(unit.getScale().toIdentityScale(number), unit);
    }

    static Temperature temperature(double number, String unitText) {
        UnitInterface<TemperatureDifference> unit = unit(unitText, TemperatureDifference.class);
        return new Temperature(quantity(number, unit), zero((Temperature.Unit) unit));
    }

    /// The number in a text that has only a number.
    static double number(String text) {
        Parts parts = Parts.of(text);
        if (!parts.unit().isEmpty()) {
            throw new IllegalArgumentException("\"" + text + "\" is not only a number.");
        }
        return parts.number();
    }

    /// The zero of the thermometer with this unit. DJUnits knows it too, but keeps it to itself.
    private static Temperature.Reference zero(Temperature.Unit unit) {
        if (unit.equals(Temperature.Unit.degC)) {
            return Temperature.Reference.CELSIUS;
        }
        if (unit.equals(Temperature.Unit.degF)) {
            return Temperature.Reference.FAHRENHEIT;
        }
        // Kelvin with a prefix, such as millikelvin, and Rankine count from the absolute zero
        if (unit.getSiPrefix() != null || unit.equals(Temperature.Unit.degR)) {
            return Temperature.Reference.KELVIN;
        }
        throw new IllegalArgumentException("JQuanta doesn't know where a temperature in "
                + unit.getStoredDisplayAbbreviation() + " starts to count. Use °C, °F or K.");
    }

    private static String number(double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(value + " is not a number that you can read again.");
        }
        if (value == 0) {
            return "0";
        }
        // valueOf, and not new BigDecimal: 0.1 is then really 0.1, and not 0.1000000000000000055511151231257827
        BigDecimal rounded = BigDecimal.valueOf(value).round(DIGITS).stripTrailingZeros();
        int power = rounded.precision() - rounded.scale() - 1;
        if (power >= SMALLEST_PLAIN_POWER && power <= LARGEST_PLAIN_POWER) {
            return rounded.toPlainString();
        }
        return rounded.movePointLeft(power).toPlainString() + "E" + power;
    }

    /// The number and the unit in a text. The unit can be empty.
    private record Parts(double number, String unit) {

        static Parts of(String text) {
            // Some files have a real minus sign, and not a hyphen
            String clean = text.strip().replace('\u2212', '-');
            Matcher matcher = NUMBER_AND_UNIT.matcher(clean);
            if (!matcher.matches()) {
                throw new IllegalArgumentException("\"" + text + "\" doesn't start with a number.");
            }
            String unit = matcher.group(2).strip();
            if (unit.startsWith(",")) {
                throw new IllegalArgumentException("There is a comma in the number of \"" + text
                        + "\". Use a dot for decimals, and nothing for thousands: 2.54 or 1500.");
            }
            double number = Double.parseDouble(matcher.group(1));
            if (Double.isInfinite(number)) {
                throw new IllegalArgumentException("The number in \"" + text + "\" is too large for a double.");
            }
            return new Parts(number, unit);
        }
    }
}
