# What changed

Every version of JQuanta Units, newest first. The version on top, with "Not released yet", is the one that is being made: add a line there for every change that you notice when you use it.

## 0.3.0

Not released yet.

## 0.2.0 (30 December 2026)

Two units together, hints when the units are wrong, and a bridge to the Java standard for units.

### Added

- `MixedUnits`: reads and writes a quantity in two or more units, such as 1 h 30 min or 5 ft 11 in.
- `Pace`: reads and writes a speed as the pace of a runner, such as 5:30 min/km.
- `UnitHints`: explains what is wrong with the units of a calculation, and what you could try. It can also look at the answer to an exercise: 3.6 times too large is often km/h instead of m/s.
- `jquanta-units-jsr385`: an extra library that changes quantities of DJUnits into those of JSR 385 (`javax.measure`), and back. You need it only together with a library that uses that standard.

### Changed

- The error for a unit of another quantity says what it is: "kg" is a unit of Mass, and not of Length. For a temperature in C, it asks if you mean degC.
- The signs ' and " are feet and inches, if you read a `Length`.

## 0.1.0 (30 December 2026)

The first version: quantities as text, and the units in a data file.

### Added

- `QuantityText`: reads and writes a quantity as text, such as 2.54 cm, 90 km/h or 20 °C. It gives the same answer on every computer, also on a Dutch one, and it knows the ways that data files write a unit, such as km², m s-1 and knots.
- `Column`: a column of a data file, with the unit in its header, such as temp [degC]. So the unit comes from the file, and not from your program.
