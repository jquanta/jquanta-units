# JQuanta Units

**What JQuanta adds to [DJUnits](https://djunits.org), the library for quantities that know their units.** It is part of [Learn and play with science, in Java](https://jquanta.dev/).

## Use DJUnits, and this only adds to it

You keep using the classes of DJUnits: `Length`, `Speed`, `Temperature` and all the others. JQuanta Units never replaces them and never wraps them. Everything that it reads is a normal quantity of DJUnits, and everything that it writes comes from one.

- **Can DJUnits do it already?** Then use DJUnits, and we don't make it again here.
- **Does an exercise need something that DJUnits doesn't have?** Then it goes here, and we offer it to the makers of DJUnits. If they take it, it leaves this library again.

It uses only Java and DJUnits, and it never opens a window. A test checks that. The order of the libraries is: DJUnits, then JQuanta Units, then [JQuanta Common](https://github.com/jquanta/jquanta-common), and then the subjects.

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
Column "wind": "m/s" is not a unit of Length that JQuanta knows.
```

`Column` reads headers and numbers. It doesn't open files, and it doesn't split lines.

## What it doesn't do yet

- **Quantities in two units**, such as 1 h 30 min, or 5 ft 11 in.
- **Units that are not in DJUnits**, such as W/m², and prices, such as €/MWh.
- **Degrees Réaumur as a temperature.** As far as we can see, that unit has the wrong size in DJUnits 6.1.0.

## Use it

It is not on Maven Central yet. After the first release, add this to the `pom.xml` of your project:

```xml
<dependency>
    <groupId>dev.jquanta</groupId>
    <artifactId>jquanta-units</artifactId>
    <version>0.1.0</version>
</dependency>
```

As long as the version begins with 0, a next version can still change how you use these classes.

- **To try a change:** `./mvnw install` puts this library on your own computer, where other projects find it.
- **You need:** Java 25 or newer. `./mvnw` gets Maven for you, and on Windows you type `.\mvnw`.
- **The tests** are partly in [a file without Java](src/test/resources/cases/08-parsing.yaml). A version of DJUnits in another language can use the same cases.

Free to use, change and share under the [BSD 3-Clause license](LICENSE).
