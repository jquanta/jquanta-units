# What changed

Every version of JQuanta Units, newest first. The version on top, with "Not released yet", is the one that is being made: add a line there for every change that you notice when you use it.

## 0.1.0

Not released yet.

The first version: quantities as text, and the units in a data file.

### Added

- `QuantityText`: reads and writes a quantity as text, such as 2.54 cm, 90 km/h or 20 °C. It gives the same answer on every computer, also on a Dutch one, and it knows the ways that data files write a unit, such as km², m s-1 and knots.
- `Column`: a column of a data file, with the unit in its header, such as temp [degC]. So the unit comes from the file, and not from your program.
