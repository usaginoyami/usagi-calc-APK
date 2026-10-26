package com.usaginoyami.calc

/** Uma unidade: como ir dela para a unidade-base da categoria e de volta. */
class UnitDef(val name: String, val symbol: String, val toBase: (Double) -> Double, val fromBase: (Double) -> Double)

class UnitCategory(val icon: String, val name: String, val units: List<UnitDef>)

object Converter {

    private fun lin(name: String, symbol: String, factor: Double) =
        UnitDef(name, symbol, { it * factor }, { it / factor })

    val categories: List<UnitCategory> = listOf(
        UnitCategory(
            "📏", "Comprimento",
            listOf(
                lin("milímetro", "mm", 0.001), lin("centímetro", "cm", 0.01), lin("metro", "m", 1.0), lin("quilômetro", "km", 1000.0),
                lin("polegada", "pol", 0.0254), lin("pé", "pé", 0.3048), lin("jarda", "jd", 0.9144), lin("milha", "mi", 1609.344),
            ),
        ),
        UnitCategory(
            "⚖️", "Massa",
            listOf(
                lin("miligrama", "mg", 1e-6), lin("grama", "g", 0.001), lin("quilograma", "kg", 1.0), lin("tonelada", "t", 1000.0),
                lin("onça", "oz", 0.028349523125), lin("libra", "lb", 0.45359237), lin("arroba", "@", 15.0),
            ),
        ),
        UnitCategory(
            "🥛", "Volume",
            listOf(
                lin("mililitro", "mL", 0.001), lin("litro", "L", 1.0), lin("metro cúbico", "m³", 1000.0),
                lin("xícara (240 mL)", "xíc", 0.24), lin("colher de sopa (15 mL)", "c.sopa", 0.015), lin("colher de chá (5 mL)", "c.chá", 0.005),
                lin("galão (EUA)", "gal", 3.785411784), lin("onça fluida (EUA)", "fl oz", 0.0295735295625),
            ),
        ),
        UnitCategory(
            "🌾", "Área",
            listOf(
                lin("centímetro²", "cm²", 1e-4), lin("metro²", "m²", 1.0), lin("hectare", "ha", 10_000.0), lin("quilômetro²", "km²", 1e6),
                lin("alqueire paulista", "alq SP", 24_200.0), lin("alqueire mineiro", "alq MG", 48_400.0),
                lin("pé²", "pé²", 0.09290304), lin("acre", "ac", 4046.8564224),
            ),
        ),
        UnitCategory(
            "🚗", "Velocidade",
            listOf(lin("metro/segundo", "m/s", 1.0), lin("quilômetro/hora", "km/h", 1 / 3.6), lin("milha/hora", "mph", 0.44704), lin("nó", "nó", 1852.0 / 3600.0)),
        ),
        UnitCategory(
            "🌡️", "Temperatura",
            listOf(
                UnitDef("Celsius", "°C", { it }, { it }),
                UnitDef("Fahrenheit", "°F", { (it - 32) * 5 / 9 }, { it * 9 / 5 + 32 }),
                UnitDef("Kelvin", "K", { it - 273.15 }, { it + 273.15 }),
            ),
        ),
        UnitCategory(
            "💾", "Dados",
            listOf(
                lin("byte", "B", 1.0), lin("quilobyte (1024 B)", "KB", 1024.0), lin("megabyte", "MB", 1024.0 * 1024),
                lin("gigabyte", "GB", 1024.0 * 1024 * 1024), lin("terabyte", "TB", 1024.0 * 1024 * 1024 * 1024),
            ),
        ),
        UnitCategory(
            "⏱️", "Tempo",
            listOf(
                lin("milissegundo", "ms", 0.001), lin("segundo", "s", 1.0), lin("minuto", "min", 60.0), lin("hora", "h", 3600.0),
                lin("dia", "d", 86_400.0), lin("semana", "sem", 604_800.0),
            ),
        ),
    )

    fun convert(value: Double, from: UnitDef, to: UnitDef): Double = to.fromBase(from.toBase(value))
}
