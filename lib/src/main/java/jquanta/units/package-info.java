/// What JQuanta adds to DJUnits. You keep using the classes of DJUnits, such as `Length` and `Speed`: this library only
/// adds to them, and never replaces them.
///
/// - [QuantityText] reads and writes a quantity as text, such as 2.54 cm.
/// - [Column] reads a column of a data file, with the unit that is in its header, such as temp \[degC\].
/// - [MixedUnits] is for two units together, such as 1 h 30 min, and [Pace] for the pace of a runner, such as 5:30 min/km.
/// - [UnitHints] explains what is wrong with the units of a calculation.
package jquanta.units;
