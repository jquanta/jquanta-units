package jquanta.units;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// This library uses only Java and DJUnits, and it never opens a window. JQuanta Common builds on it, and not the other way
/// around.
public class OnlyDjunitsTest {

    @Test
    public void testImports() throws IOException {
        List<String> imports;
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            imports = files.filter(file -> file.toString().endsWith(".java")).flatMap(OnlyDjunitsTest::imports).toList();
        }
        assertFalse(imports.isEmpty());
        List<String> wrong = imports.stream().filter(name -> !name.startsWith("org.djunits.")
                && (!name.startsWith("java.") || name.startsWith("java.awt."))).toList();
        assertTrue(wrong.isEmpty(), () -> "Not Java or DJUnits, or a window: " + wrong);
    }

    private static Stream<String> imports(Path file) {
        try {
            return Files.readAllLines(file).stream().filter(line -> line.startsWith("import "))
                    .map(line -> line.replaceFirst("import (static )?", ""));
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }
}
