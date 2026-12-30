package jquanta.units;

import org.djunits.quantity.Length;
import org.djunits.quantity.Speed;
import org.djunits.unit.UnitInterface;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/// The pace of a runner: how many minutes for every kilometer, such as 5:30 min/km.
///
/// ```java
/// Speed speed = Pace.read("5:30 min/km");
/// Pace.text(new Speed(12, Speed.Unit.km_h));           // "5:00 min/km"
/// ```
///
/// A pace is another way to write a speed. So there is no type for it: you calculate with the `Speed` of DJUnits. Be careful with
/// an average: a runner who does one kilometer in 4 minutes and one in 6 has an average pace of 5:00, but the average of the two
/// speeds is something else.
public final class Pace {

    private static final Pattern PACE =
            Pattern.compile("(\\d{1,5}):([0-5]\\d(?:\\.\\d+)?)\\s*(?:min(?:utes)?)?\\s*(?:/|per )\\s*(.+)");
    private static final double SECONDS = 60;

    private Pace() {
    }

    /// Reads a pace, such as "5:30 min/km", "5:30 /km" or "8:51 min/mi".
    ///
    /// @throws IllegalArgumentException if the text isn't like that, or if the pace is 0:00
    public static Speed read(String text) {
        Matcher matcher = PACE.matcher(text.strip());
        if (!matcher.matches()) {
            throw new IllegalArgumentException("\"" + text + "\" is not a pace, such as 5:30 min/km.");
        }
        double seconds = SECONDS * Integer.parseInt(matcher.group(1)) + Double.parseDouble(matcher.group(2));
        if (seconds == 0) {
            throw new IllegalArgumentException("Nobody runs that fast: \"" + text + "\".");
        }
        UnitInterface<Length> distance = UnitNames.find(matcher.group(3), Length.class);
        return Speed.ofSi(distance.getScale().toIdentityScale(1) / seconds, Speed.Unit.km_h);
    }

    /// Writes a speed as minutes and seconds for every kilometer, such as "5:30 min/km".
    ///
    /// @throws IllegalArgumentException if the speed is not more than 0
    public static String text(Speed speed) {
        return text(speed, Length.Unit.km);
    }

    /// Writes a speed as minutes and seconds for every kilometer, mile or another distance, such as "8:51 min/mi".
    ///
    /// @throws IllegalArgumentException if the speed is not more than 0
    public static String text(Speed speed, Length.Unit distance) {
        double seconds = distance.getScale().toIdentityScale(1) / speed.si();
        if (!(seconds > 0) || Double.isInfinite(seconds)) {
            throw new IllegalArgumentException("Only something that moves forward has a pace, and not " + speed.si() + " m/s.");
        }
        long whole = Math.round(seconds);
        return String.format(Locale.ROOT, "%d:%02d min/%s", whole / 60, whole % 60, distance.getStoredDisplayAbbreviation());
    }
}
