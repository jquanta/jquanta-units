package jquanta.units;

import org.djunits.quantity.Dimensionless;
import org.djunits.quantity.Energy;
import org.djunits.quantity.Length;
import org.djunits.quantity.Mass;
import org.djunits.quantity.Speed;
import org.djunits.quantity.Temperature;
import org.djunits.quantity.TemperatureDifference;
import org.djunits.quantity.def.Quantity;
import org.djunits.unit.UnitInterface;
import org.djunits.unit.system.UnitSystem;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class QuantityTextTest {

    @Test
    public void testWriteIsTheSameInEveryLanguage() {
        for (String language : List.of("en-US", "nl-NL", "fr-FR", "da-DK")) {
            ReferenceCasesTest.inLanguage(language, () -> {
                assertEquals("2.54 cm", QuantityText.write(new Length(2.54, Length.Unit.cm)));
                assertEquals("90 km/h", QuantityText.write(new Speed(25, Speed.Unit.m_s), Speed.Unit.km_h));
            });
        }
    }

    @Test
    public void testWriteNumbers() {
        assertEquals("0 m", QuantityText.write(Length.ZERO));
        assertEquals("0 m", QuantityText.write(new Length(-0.0, Length.Unit.m)));
        assertEquals("-0.1 m", QuantityText.write(new Length(-0.1, Length.Unit.m)));
        assertEquals("1500000 m", QuantityText.write(new Length(1.5e6, Length.Unit.m)));
        assertEquals("1.989E30 kg", QuantityText.write(new Mass(1.989e30, Mass.Unit.kg)));
        assertEquals("1.602E-19 J", QuantityText.write(new Energy(1.602e-19, Energy.Unit.J)));
        assertEquals("0.35", QuantityText.write(Dimensionless.ofSi(0.35)));
        assertThrows(IllegalArgumentException.class, () -> QuantityText.write(Length.NaN));
        assertThrows(IllegalArgumentException.class, () -> QuantityText.write(Length.POSITIVE_INFINITY));
    }

    @Test
    public void testWriteTemperatures() {
        Temperature room = QuantityText.readTemperature("20 °C");
        assertEquals("20 degC", QuantityText.write(room));
        assertEquals("293.15 K", QuantityText.write(room, Temperature.Unit.K));
        assertEquals("68 degF", QuantityText.write(room, Temperature.Unit.degF));
        // Here DJUnits counts 20 degrees from the absolute zero, so this is very cold
        assertEquals("-253.15 degC", QuantityText.write(Temperature.valueOf("20 degC")));
        assertThrows(IllegalArgumentException.class, () -> QuantityText.write(room, Temperature.Unit.degRe));
    }

    /// Every unit of every quantity in DJUnits can be written, and read again.
    @Test
    public void testEveryUnitOfDjunits() throws Exception {
        int units = 0;
        List<String> wrong = new ArrayList<>();
        for (Class<?> type : quantities()) {
            units += roundTrips(type, wrong);
        }
        assertTrue(wrong.isEmpty(), () -> String.join("\n", wrong));
        assertTrue(units > 700, "Only " + units + " units");
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static int roundTrips(Class<?> type, List<String> wrong) throws ReflectiveOperationException {
        Quantity zero = (Quantity) type.getField("ZERO").get(null);
        String name = org.djunits.unit.Units.unitClassName(zero.getDisplayUnit().getClass()).replace(".Unit", "");
        Map<String, UnitInterface<?>> units = org.djunits.unit.Units.registeredUnits().get(name);
        for (UnitInterface unit : units.values()) {
            String text = "1.25" + (unit.getId().isBlank() ? "" : " " + unit.getId());
            try {
                Quantity read = QuantityText.read(text, (Class) type);
                if (read.getDisplayUnit() != unit || !QuantityText.write(read).equals(text)) {
                    wrong.add(type.getSimpleName() + ": " + text + " became " + QuantityText.write(read));
                }
                Quantity shown = QuantityText.read("1.25 " + unit.getStoredDisplayAbbreviation(), (Class) type);
                if (Math.abs(shown.si() - read.si()) > 1e-12 * read.si()) {
                    wrong.add(type.getSimpleName() + ": " + unit.getStoredDisplayAbbreviation() + " is another unit");
                }
            } catch (IllegalArgumentException e) {
                wrong.add(type.getSimpleName() + ": " + e.getMessage());
            }
        }
        return units.size();
    }

    private static List<Class<?>> quantities() throws IOException {
        URI jar = URI.create("jar:" + Length.class.getProtectionDomain().getCodeSource().getLocation());
        List<Class<?>> found = new ArrayList<>();
        try (FileSystem files = FileSystems.newFileSystem(jar, Map.of());
                Stream<java.nio.file.Path> list = Files.list(files.getPath("/org/djunits/quantity"))) {
            for (String file : list.map(p -> p.getFileName().toString()).sorted().toList()) {
                if (file.matches("[A-Za-z]+\\.class")) {
                    Class<?> type = Class.forName("org.djunits.quantity." + file.replace(".class", ""));
                    // SIQuantity has no units of its own
                    if (Quantity.class.isAssignableFrom(type) && !type.getSimpleName().equals("SIQuantity")) {
                        found.add(type);
                    }
                }
            }
        } catch (ClassNotFoundException e) {
            throw new AssertionError(e);
        }
        assertTrue(found.size() > 40, "Only " + found.size() + " quantities");
        return found;
    }

    @Test
    public void testUnit() {
        assertSame(Speed.Unit.km_h, QuantityText.unit("km/h", Speed.class));
        assertEquals(90, new Speed(25, Speed.Unit.m_s).getInUnit(QuantityText.unit("km/h", Speed.class)), 1e-12);
    }

    @Test
    public void testUnitOfYourOwn() {
        Length.Unit step = Length.Unit.m.deriveUnit("step", "step", 0.75, UnitSystem.OTHER);
        try {
            assertEquals(7500, QuantityText.read("10000 steps", Length.class).si(), 1e-9);
        } finally {
            org.djunits.unit.Units.unregister(step);
        }
    }

    @Test
    public void testMessages() {
        assertEquals("\"KM\" is not a unit of Length that JQuanta knows. Do you mean km?", message("3 KM"));
        assertEquals("\"kg\" is a unit of Mass, and not of Length.", message("3 kg"));
        assertEquals("\"C\" is not a unit of Temperature that JQuanta knows. Do you mean degC?",
                assertThrows(IllegalArgumentException.class, () -> QuantityText.readTemperature("3 C")).getMessage());
        assertEquals("There is no unit. A Length needs one, such as m.", message("3"));
        assertEquals("There is a comma in the number of \"2,54 cm\". Use a dot for decimals, and nothing for thousands: "
                + "2.54 or 1500.", message("2,54 cm"));
    }

    private static String message(String text) {
        return assertThrows(IllegalArgumentException.class, () -> QuantityText.read(text, Length.class)).getMessage();
    }

    @Test
    public void testTemperatureDifference() {
        assertEquals(5, QuantityText.read("5 °C", TemperatureDifference.class).si(), 1e-12);
    }
}
