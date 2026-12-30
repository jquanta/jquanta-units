# JQuanta Units

**What JQuanta adds to [DJUnits](https://djunits.org), the library for quantities that know their units.** It is part of [Learn and play with science, in Java](https://jquanta.dev/).

## Use DJUnits, and this only adds to it

You keep using the classes of DJUnits: `Length`, `Speed`, `Temperature` and all the others. JQuanta Units never replaces them and never wraps them. Everything that it reads is a normal quantity of DJUnits, and everything that it writes comes from one.

- **Can DJUnits do it already?** Then use DJUnits, and we don't make it again here.
- **Does an exercise need something that DJUnits doesn't have?** Then it goes here, and we offer it to the makers of DJUnits. If they take it, it leaves this library again.

The library `jquanta-units` uses only Java and DJUnits, and it never opens a window. A test checks that. The order of the libraries is: DJUnits, then JQuanta Units, then [JQuanta Common](https://github.com/jquanta/jquanta-common), and then the subjects.

## Read and write a quantity

```java
Length width = QuantityText.read("2.54 cm", Length.class);
Temperature tea = QuantityText.readTemperature("60 °C");

QuantityText.write(width);                       // "2.54 cm"
QuantityText.write(width, Length.Unit.mm);       // "25.4 mm"
QuantityText.write(tea, Temperature.Unit.K);     // "333.15 K"
```

**Why not `Length.valueOf("2.54 cm")` of DJUnits?** That one follows the language of your computer. It is good for a person who types a number. But a file with data is the same everywhere, and then it goes wrong without an error:

| On a Dutch computer | DJUnits 6.1.0 | JQuanta Units |
|---|---|---|
| `2.54 cm` | 254 cm | 2.54 cm |
| `1.500 km` | 1500 km | 1.5 km |

There is one more surprise, on every computer: `Temperature.valueOf("20 degC")` counts from the absolute zero, so it is -253.15 °C. Only `Temperature.valueOf("20 degC", Temperature.Reference.CELSIUS)` is 20 °C. `readTemperature` looks at the unit to know where to start.

**A unit can be written in many ways.** These are all the same:

| The unit | What you can write |
|---|---|
| Square kilometer | `km2`, `km²`, `km^2`, `km**2`, `square kilometers` |
| Meter per second | `m/s`, `m s-1`, `m·s⁻¹`, `meters per second` |
| Degree Celsius | `degC`, `°C`, `℃`, `degrees Celsius` |
| Micrometer | `mum`, `µm`, `micrometers` |
| Knot | `kt`, `kn`, `knots` |

Every unit of DJUnits works, and also a unit that you make yourself. Capitals count, because a mW is not a MW. A unit that it doesn't know is always an error, and never a guess:

```
"KM" is not a unit of Length that JQuanta knows. Do you mean km?
```

**A number always has a decimal dot.** `2,54 cm` is an error, because in one country that is 2.54 and in another one 254.

## Read a column of a data file

A good data file says its units in the header:

```
time,wind (m/s),temp [degC]
12:00,7.5,18.2
```

```java
String[] headers = lines.getFirst().split(",");
Column wind = Column.of(headers[1]);
Column temp = Column.of(headers[2]);

Speed speed = wind.read("7.5", Speed.class);                 // 7.5 m/s
Temperature temperature = temp.readTemperature("18.2");      // 18.2 °C
```

Now the unit comes from the file. If somebody makes a new file in km/h, your program is still right. And if you mix up two columns, you get an error, and not a wrong answer:

```
Column "wind": "m/s" is a unit of Speed, and not of Length.
```

`Column` reads headers and numbers. It doesn't open files, and it doesn't split lines.

## Two units together

People say 1 hour and 30 minutes, and not 1.5 hours. `MixedUnits` reads and writes that:

```java
Duration film = MixedUnits.read("1 h 30 min", Duration.class);
Length tall = MixedUnits.read("5 ft 11 in", Length.class);

MixedUnits.text(film, Duration.Unit.h, Duration.Unit.min);    // "1 h 30 min"
MixedUnits.text(tall, Length.Unit.ft, Length.Unit.in);        // "5 ft 11 in"
```

`1h30min`, `5' 11"` and an angle such as `52° 22′ 30″` work too. The last number is always rounded to a whole one, so you never get 1 h 59 min 60 s.

A runner has a pace: how many minutes for every kilometer. That is another way to write a speed, so you get a normal `Speed`:

```java
Speed speed = Pace.read("5:30 min/km");
Pace.text(speed);                       // "5:30 min/km"
Pace.text(speed, Length.Unit.mi);       // "8:51 min/mi"
```

## Hints when the units are wrong

If you multiply or divide two quantities, DJUnits doesn't always know what comes out. Then you say it yourself, and `UnitHints` checks it. Here somebody forgot to divide by the time:

```java
Force force = UnitHints.as(mass.multiply(speed), Force.class);
```

```
This is a momentum (kg·m/s), and not a force (kg·m/s²). Try to divide it by a duration.
```

There are two more. They give a text if there is something to say:

```java
UnitHints.adding(distance, time);
// You can't add or subtract a length (m) and a duration (s): only quantities of
// the same kind. If you divide them, you get a speed.

UnitHints.answer(yourSpeed, rightSpeed);
// Your answer is about 3.6 times too large. Did you mix up km/h and m/s?
```

`answer` is for an exercise that checks an answer. It never tells the right one. A hint is only a guess: it looks at the units and the size of the number, and not at your program.

## The bridge to JSR 385

There is a Java standard for units: JSR 385, with the package `javax.measure`. Some libraries, for example for maps, use it. If you work with one of those, there is a small extra library, `jquanta-units-jsr385`. All others don't need it.

```java
var height = Jsr385.toStandard(mountain, javax.measure.quantity.Length.class);
Length same = Jsr385.fromStandard(height, Length.class);
```

- **It knows 19 kinds of quantities**, and also temperatures. They are in one list in [Jsr385.java](jsr385/src/main/java/jquanta/units/jsr385/Jsr385.java). Anything else is an error, and never a guess.
- **A temperature is not a difference between temperatures.** 5 °C is 278.15 K, but 5 °C more is 5 K more. So they have their own methods.
- **1 Hz is not 1 rad/s.** The standard says that they have the same dimension, but a full circle is 2π rad. The bridge says no to that one.

## What it doesn't do yet

- **Units that are not in DJUnits**, such as W/m², and prices, such as €/MWh.
- **Degrees Réaumur as a temperature.** As far as we can see, that unit has the wrong size in DJUnits 6.1.0.

## Use it

Version 0.2.0 is not on Maven Central yet. After its release, add this to the `pom.xml` of your project:

```xml
<dependency>
    <groupId>dev.jquanta</groupId>
    <artifactId>jquanta-units</artifactId>
    <version>0.2.0</version>
</dependency>
```

For the bridge, the `artifactId` is `jquanta-units-jsr385`.

As long as the version begins with 0, a next version can still change how you use these classes.

- **To try a change:** `./mvnw install` puts this library on your own computer, where other projects find it.
- **You need:** Java 25 or newer. `./mvnw` gets Maven for you, and on Windows you type `.\mvnw`.
- **The tests** are partly in [files without Java](lib/src/test/resources/cases). A version of DJUnits in another language can use the same cases.

Free to use, change and share under the [BSD 3-Clause license](LICENSE).
