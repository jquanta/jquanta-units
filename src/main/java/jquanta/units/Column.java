package jquanta.units;

import org.djunits.quantity.Temperature;
import org.djunits.quantity.def.Quantity;

/// A column of a data file, with the unit that is in its header, such as "temp \[degC\]" or "wind (m/s)".
///
/// ```java
/// Column wind = Column.of("wind (m/s)");
/// Speed speed = wind.read("7.5", Speed.class);          // 7.5 m/s
/// ```
///
/// Then the unit comes from the file, and not from your program. If somebody makes a new file in km/h, your program is still
/// right. And if you mix up two columns, you get an error, and not a wrong answer.
///
/// @param name what is in the column, such as "temp"
/// @param unit the unit as it is in the file, such as "degC". It is empty if the header has none
public record Column(String name, String unit) {

    /// Excel sometimes puts this invisible sign at the start of a file, so in the first header.
    private static final String BYTE_ORDER_MARK = "\uFEFF";

    /// Reads a header. The unit is at the end, in square or in round brackets. A header without brackets, such as "year", has no
    /// unit.
    public static Column of(String header) {
        String text = header.startsWith(BYTE_ORDER_MARK) ? header.substring(1).strip() : header.strip();
        int start = startOfUnit(text);
        return start < 0 ? new Column(text, "")
                : new Column(text.substring(0, start).strip(), text.substring(start + 1, text.length() - 1).strip());
    }

    /// Reads one number of this column, such as "7.5".
    ///
    /// @param number the number, without its unit
    /// @param type what it should be, such as `Speed.class`
    /// @throws IllegalArgumentException if it is not a number, or if the unit of this column is not a unit of this type
    public <Q extends Quantity<Q>> Q read(String number, Class<Q> type) {
        try {
            return QuantityText.quantity(QuantityText.number(number), QuantityText.unit(unit, type));
        } catch (IllegalArgumentException e) {
            throw inThisColumn(e);
        }
    }

    /// Reads one temperature of this column. For a difference between two temperatures, use
    /// `read(number, TemperatureDifference.class)`.
    ///
    /// @throws IllegalArgumentException if it is not a number, or if the unit of this column is not a unit of temperature
    public Temperature readTemperature(String number) {
        try {
            return QuantityText.temperature(QuantityText.number(number), unit);
        } catch (IllegalArgumentException e) {
            throw inThisColumn(e);
        }
    }

    private IllegalArgumentException inThisColumn(IllegalArgumentException e) {
        return new IllegalArgumentException("Column \"" + name + "\": " + e.getMessage(), e);
    }

    /// The place of the bracket that opens the unit, or -1. A unit can have brackets itself, such as gal(US).
    private static int startOfUnit(String text) {
        if (!text.endsWith("]") && !text.endsWith(")")) {
            return -1;
        }
        char close = text.charAt(text.length() - 1);
        char open = close == ']' ? '[' : '(';
        int depth = 0;
        for (int i = text.length() - 1; i >= 0; i--) {
            if (text.charAt(i) == close) {
                depth++;
            } else if (text.charAt(i) == open && --depth == 0) {
                return i;
            }
        }
        return -1;
    }
}
