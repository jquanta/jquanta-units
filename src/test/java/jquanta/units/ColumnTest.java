package jquanta.units;

import org.djunits.quantity.Length;
import org.djunits.quantity.Speed;
import org.djunits.quantity.Temperature;
import org.djunits.quantity.TemperatureDifference;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class ColumnTest {

    @Test
    public void testRead() {
        assertEquals(new Speed(7.5, Speed.Unit.m_s), Column.of("wind (m/s)").read(" 7.5 ", Speed.class));
        assertEquals(new Speed(27, Speed.Unit.km_h), Column.of("wind (km/h)").read("27", Speed.class));
    }

    @Test
    public void testReadTemperature() {
        Column column = Column.of("temp [degC]");
        assertEquals(293.15, column.readTemperature("20").relativeTo(Temperature.Reference.KELVIN).si(), 1e-12);
        assertEquals(20, column.read("20", TemperatureDifference.class).si(), 1e-12);
    }

    @Test
    public void testMessages() {
        Column wind = Column.of("wind (m/s)");
        assertEquals("Column \"wind\": \"m/s\" is not a unit of Length that JQuanta knows.",
                message(() -> wind.read("7.5", Length.class)));
        assertEquals("Column \"wind\": \"\" doesn't start with a number.", message(() -> wind.read("", Speed.class)));
        assertEquals("Column \"wind\": \"7.5 km/h\" is not only a number.",
                message(() -> wind.read("7.5 km/h", Speed.class)));
        assertEquals("Column \"year\": There is no unit. A Length needs one, such as m.",
                message(() -> Column.of("year").read("1953", Length.class)));
        assertEquals("Column \"wind\": \"m/s\" is not a unit of TemperatureDifference that JQuanta knows.",
                message(() -> wind.readTemperature("7.5")));
    }

    private static String message(org.junit.jupiter.api.function.Executable test) {
        return assertThrows(IllegalArgumentException.class, test).getMessage();
    }

    @Test
    public void testHeaderWithOnlyAClosingBracket() {
        assertEquals(new Column("temp degC]", ""), Column.of("temp degC]"));
    }
}
