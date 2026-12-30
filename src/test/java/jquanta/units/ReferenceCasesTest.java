package jquanta.units;

import org.djunits.quantity.Temperature;
import org.djunits.quantity.def.Quantity;
import org.djunits.unit.UnitInterface;
import org.djunits.unit.Unitless;
import org.djunits.unit.Units;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Runs the cases of `08-parsing.yaml`, on a computer in English, in Dutch, in French and in Danish. A Dutch computer writes
/// 2,54, and calls an hour "u".
public class ReferenceCasesTest {

    private static final List<String> LANGUAGES = List.of("en-US", "nl-NL", "fr-FR", "da-DK");
    /// What the message of an error should have in it
    private static final Map<String, String> ERRORS = Map.of("NOT_A_NUMBER", "number", "MISSING_UNIT", "There is no unit",
            "UNKNOWN_UNIT", "is not a unit of", "BELOW_ABSOLUTE_ZERO", "below absolute zero");

    @TestFactory
    Stream<DynamicTest> cases() throws IOException {
        List<Map<String, Object>> cases;
        try (InputStream file = getClass().getResourceAsStream("/cases/08-parsing.yaml")) {
            cases = new Yaml().load(file);
        }
        assertEquals(cases.size(), cases.stream().map(c -> c.get("id")).distinct().count(), "every id is there once");
        return LANGUAGES.stream().flatMap(language -> cases.stream().map(
                c -> DynamicTest.dynamicTest(c.get("id") + " " + language, () -> inLanguage(language, () -> run(c)))));
    }

    static void inLanguage(String language, Runnable test) {
        Locale before = Locale.getDefault();
        Locale.setDefault(Locale.forLanguageTag(language));
        try {
            test.run();
        } finally {
            Locale.setDefault(before);
        }
    }

    @SuppressWarnings("unchecked")
    private static void run(Map<String, Object> c) {
        String input = (String) c.get("input");
        Map<String, Object> expect = (Map<String, Object>) c.get("expect");
        if (c.get("op").equals("parse_header")) {
            assertEquals(new Column((String) expect.get("name"), (String) expect.get("unit")), Column.of(input));
            return;
        }
        String quantity = (String) c.get("quantity");
        if (expect.containsKey("error")) {
            String message = assertThrows(IllegalArgumentException.class, () -> read(input, quantity)).getMessage();
            assertTrue(message.contains(ERRORS.get((String) expect.get("error"))), message);
            return;
        }
        double value = ((Number) expect.get("value")).doubleValue();
        Object result = read(input, quantity);
        if (result instanceof Temperature t) {
            assertClose(value, t.getQuantity().getInUnit());
            assertEquals(expect.get("unit"), neutralName(t.getDisplayUnit()));
            assertClose(((Number) expect.get("kelvin")).doubleValue(), t.relativeTo(Temperature.Reference.KELVIN).si());
        } else {
            Quantity<?> q = (Quantity<?>) result;
            assertClose(value, q.getInUnit());
            assertEquals(expect.get("unit"), neutralName(q.getDisplayUnit()));
            if (expect.containsKey("kelvin")) {
                assertClose(((Number) expect.get("kelvin")).doubleValue(), q.si());
            }
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object read(String input, String quantity) {
        if (quantity.equals("Temperature")) {
            return QuantityText.readTemperature(input);
        }
        try {
            return QuantityText.read(input, (Class) Class.forName("org.djunits.quantity." + quantity));
        } catch (ClassNotFoundException e) {
            throw new AssertionError(e);
        }
    }

    /// For example Speed.kilometer_per_hour
    private static String neutralName(UnitInterface<?> unit) {
        if (unit instanceof Unitless) {
            return "Dimensionless.unitless";
        }
        String quantity = Units.unitClassName(unit.getClass()).replace(".Unit", "");
        return quantity + "." + unit.getStoredName().replaceAll("[ ()]+", "_").replaceAll("_$", "").replace("Celsius", "celsius")
                .replace("Fahrenheit", "fahrenheit");
    }

    private static void assertClose(double expected, double actual) {
        assertEquals(expected, actual, Math.abs(expected) * 1e-12);
    }
}
