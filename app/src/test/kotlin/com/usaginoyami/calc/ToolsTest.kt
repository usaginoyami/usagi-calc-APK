package com.usaginoyami.calc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class ToolsTest {

    private fun tool(name: String) = Tools.all.first { it.name == name }

    private fun run(name: String, vararg values: String): Map<String, String> {
        val t = tool(name)
        return t.run(Args(t.fields, values.toList())).toMap()
    }

    private fun fails(name: String, vararg values: String): String {
        try {
            run(name, *values)
        } catch (e: ToolException) {
            return e.message.orEmpty()
        }
        fail("esperava ToolException")
        return ""
    }

    @Test fun numbersParseBrazilianAndPlain() {
        assertEquals(1234.56, Num.parse("1.234,56")!!, 1e-9)
        assertEquals(1234.56, Num.parse("1234,56")!!, 1e-9)
        assertEquals(1234.56, Num.parse("1234.56")!!, 1e-9)
        assertEquals(-3.5, Num.parse(" -3,5 ")!!, 1e-9)
        assertNull(Num.parse(""))
        assertNull(Num.parse("abc"))
    }

    @Test fun numbersFormat() {
        assertEquals("1.234,56", Num.fmt(1234.56))
        assertEquals("0,00", Num.fmt(-0.001))
        assertEquals("-1.000.000,00", Num.fmt(-1_000_000.0))
        assertEquals("R$ 89,90", Num.money(89.9))
        assertEquals("12,5%", Num.percent(12.5, 1))
    }

    @Test fun discount() {
        val r = run("Desconto", "200", "15")
        assertEquals("R$ 30,00", r["Valor do desconto"])
        assertEquals("R$ 170,00", r["Preço final"])
        assertEquals("R$ 220,00", run("Desconto", "200", "-10")["Preço final"])
        fails("Desconto", "200", "150")
        assertTrue(fails("Desconto", "", "10").contains("Preço"))
    }

    @Test fun whatDiscount() {
        val r = run("Quanto foi de desconto?", "250", "200")
        assertEquals("20,00%", r["Desconto"])
        assertEquals("R$ 50,00", r["Economia"])
    }

    @Test fun installments() {
        // Sem juros é só dividir.
        assertEquals("R$ 100,00", run("Parcelas", "1200", "12", "0")["Parcela"])
        // 10.000 em 12x a 2% a.m. → parcela de R$ 945,60 (valor de referência da Tabela Price).
        val r = run("Parcelas", "10000", "12", "2")
        assertEquals("R$ 945,60", r["Parcela"])
        assertEquals("R$ 11.347,20", r["Total pago"])
        assertEquals("R$ 1.347,20", r["Total de juros"])
        fails("Parcelas", "1000", "2,5", "1")
        fails("Parcelas", "1000", "12", "-1")
    }

    @Test fun marginAndMarkup() {
        val r = run("Lucro e margem", "60", "100")
        assertEquals("R$ 40,00", r["Lucro"])
        assertEquals("40,00%", r["Margem (sobre a venda)"])
        assertEquals("66,67%", r["Markup (sobre o custo)"])
        val p = run("Preço pela margem", "60", "40")
        assertEquals("R$ 100,00", p["Preço de venda"])
        fails("Preço pela margem", "60", "100")
    }

    @Test fun percentages() {
        assertEquals("30", run("X% de Y", "15", "200")["Resultado"])
        assertEquals("25,00%", run("X é quantos % de Y", "50", "200")["Porcentagem"])
        val v = run("Variação %", "80", "100")
        assertEquals("+25,00%", v["Variação"])
        assertEquals("20", v["Diferença"])
        assertEquals("-50,00%", run("Variação %", "100", "50")["Variação"])
        fails("X é quantos % de Y", "5", "0")
    }

    @Test fun bmi() {
        val r = run("IMC", "70", "1,75")
        assertEquals("22,9", r["IMC"])
        assertEquals("Peso normal", r["Faixa"])
        // Altura em centímetros também vale.
        assertEquals("22,9", run("IMC", "70", "175")["IMC"])
        assertEquals("Obesidade grau 1", Tools.bmiClass(31.0))
    }

    @Test fun datesParse() {
        assertEquals("25/12/2026", Dates.format(Dates.parse("25/12/2026")!!))
        assertEquals("25/12/2026", Dates.format(Dates.parse("25122026")!!))
        assertEquals("05/03/2026", Dates.format(Dates.parse("5-3-26")!!))
        assertNull(Dates.parse("31/02/2026"))
        assertNull(Dates.parse("hoje"))
    }

    @Test fun betweenDates() {
        val r = run("Entre datas", "01/01/2026", "01/03/2026")
        assertEquals("59", r["Dias"])
        assertEquals("8 sem. e 3 d.", r["Semanas"])
        assertEquals("0 a, 2 m, 0 d", r["Anos, meses e dias"])
        // 01/01/2026 é quinta-feira; de 01/01 a 08/01 (7 dias) há 5 dias úteis.
        assertEquals("5", run("Entre datas", "01/01/2026", "08/01/2026")["Dias úteis (seg–sex)"])
        // Datas invertidas dão o mesmo número, com aviso.
        assertTrue(run("Entre datas", "01/03/2026", "01/01/2026")["Dias"]!!.startsWith("59"))
        assertEquals("0", run("Entre datas", "10/10/2026", "10/10/2026")["Dias úteis (seg–sex)"])
    }

    @Test fun businessDaysMatchBruteForce() {
        val start = java.time.LocalDate.of(2026, 1, 1)
        for (a in 0L..20L) for (b in 0L..40L) {
            val from = start.plusDays(a)
            val to = start.plusDays(a + b)
            var brute = 0L
            var d = from
            while (d < to) {
                if (d.dayOfWeek != java.time.DayOfWeek.SATURDAY && d.dayOfWeek != java.time.DayOfWeek.SUNDAY) brute++
                d = d.plusDays(1)
            }
            assertEquals("$from → $to", brute, Dates.businessDays(from, to))
        }
    }

    @Test fun addDays() {
        val r = run("Somar dias a uma data", "25/12/2026", "10")
        assertEquals("04/01/2027", r["Nova data"])
        assertEquals("segunda-feira", r["Dia da semana"])
        assertEquals("15/12/2026", run("Somar dias a uma data", "25/12/2026", "-10")["Nova data"])
        fails("Somar dias a uma data", "25/12/2026", "1,5")
    }

    @Test fun converterLinear() {
        fun conv(cat: String, from: String, to: String, v: Double): Double {
            val c = Converter.categories.first { it.name == cat }
            return Converter.convert(v, c.units.first { it.symbol == from }, c.units.first { it.symbol == to })
        }
        assertEquals(1000.0, conv("Comprimento", "km", "m", 1.0), 1e-9)
        assertEquals(2.54, conv("Comprimento", "pol", "cm", 1.0), 1e-9)
        assertEquals(1.0, conv("Massa", "@", "kg", 1.0) / 15.0, 1e-9)
        assertEquals(2.0, conv("Área", "alq MG", "alq SP", 1.0), 1e-9)
        assertEquals(2.42, conv("Área", "alq SP", "ha", 1.0), 1e-9)
        assertEquals(100.0, conv("Velocidade", "km/h", "km/h", 100.0), 1e-9)
        assertEquals(27.7777777, conv("Velocidade", "km/h", "m/s", 100.0), 1e-5)
        assertEquals(1024.0, conv("Dados", "MB", "KB", 1.0), 1e-9)
        assertEquals(90.0, conv("Tempo", "h", "min", 1.5), 1e-9)
    }

    @Test fun converterTemperature() {
        val t = Converter.categories.first { it.name == "Temperatura" }.units
        val c = t.first { it.symbol == "°C" }
        val f = t.first { it.symbol == "°F" }
        val k = t.first { it.symbol == "K" }
        assertEquals(212.0, Converter.convert(100.0, c, f), 1e-9)
        assertEquals(-40.0, Converter.convert(-40.0, f, c), 1e-9)
        assertEquals(273.15, Converter.convert(0.0, c, k), 1e-9)
        assertEquals(37.0, Converter.convert(98.6, f, c), 1e-9)
    }

    @Test fun everyUnitRoundTrips() {
        for (cat in Converter.categories) for (a in cat.units) for (b in cat.units) {
            val there = Converter.convert(123.456, a, b)
            val back = Converter.convert(there, b, a)
            assertEquals("${cat.name} ${a.symbol}→${b.symbol}", 123.456, back, 1e-6)
        }
    }

    @Test fun historyRoundTrip() {
        val items = listOf(HistoryItem("2+2", "4"), HistoryItem("√(9)×π", "9.42477796077"), HistoryItem("tab\tnova\nlinha ç", "é"))
        assertEquals(items, HistoryCodec.decode(HistoryCodec.encode(items)))
        assertEquals(emptyList<HistoryItem>(), HistoryCodec.decode(""))
        // Lixo no meio não derruba o resto.
        assertEquals(1, HistoryCodec.decode("lixo\n" + HistoryCodec.encode(items.take(1))).size)
        val many = List(250) { HistoryItem("$it+1", "${it + 1}") }
        assertEquals(HistoryCodec.MAX_ITEMS, HistoryCodec.decode(HistoryCodec.encode(many)).size)
    }
}
