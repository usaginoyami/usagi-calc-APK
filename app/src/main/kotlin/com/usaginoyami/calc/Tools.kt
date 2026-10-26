package com.usaginoyami.calc

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.pow

/** Entrada inválida numa ferramenta: a mensagem aparece para a pessoa. */
class ToolException(message: String) : Exception(message)

/** Números no jeito brasileiro: lê "1.234,56", "1234,56" e "1234.56"; escreve "1.234,56". */
object Num {
    fun parse(text: String): Double? {
        val t = text.trim().replace(" ", "")
        if (t.isEmpty()) return null
        val normal = when {
            t.contains(',') && t.contains('.') -> t.replace(".", "").replace(',', '.')
            else -> t.replace(',', '.')
        }
        return normal.toDoubleOrNull()?.takeIf { it.isFinite() }
    }

    /** Valor com [decimals] casas, separador de milhar e vírgula decimal. */
    fun fmt(value: Double, decimals: Int = 2): String {
        val s = BigDecimal(value).setScale(decimals, RoundingMode.HALF_UP).toPlainString()
        val negative = s.startsWith("-")
        val body = if (negative) s.drop(1) else s
        val intPart = body.substringBefore('.')
        val frac = if (body.contains('.')) body.substringAfter('.') else ""
        val grouped = intPart.reversed().chunked(3).joinToString(".").reversed()
        val out = if (frac.isEmpty()) grouped else "$grouped,$frac"
        // "-0,00" vira "0,00".
        return if (negative && out.any { it in '1'..'9' }) "-$out" else out
    }

    fun money(value: Double): String = "R$ " + fmt(value, 2)

    fun percent(value: Double, decimals: Int = 2): String = fmt(value, decimals) + "%"

    /** Sem casas sobrando: 12,5 / 3 / 0,333333333333. */
    fun plain(value: Double): String = CalcEngine.format(value).replace('.', ',')
}

/** SIGNED = pode ser negativo (o teclado de números do Android não tem "−", então usa o teclado de texto). */
enum class FieldKind { NUMBER, SIGNED, DATE }

class ToolField(val label: String, val hint: String = "", val kind: FieldKind = FieldKind.NUMBER)

/** Ferramenta simples: campos de texto → linhas "título → valor". */
class Tool(
    val icon: String,
    val name: String,
    val summary: String,
    val fields: List<ToolField>,
    val run: (Args) -> List<Pair<String, String>>,
)

class Args(private val tool: List<ToolField>, private val values: List<String>) {
    fun num(i: Int): Double =
        Num.parse(values.getOrElse(i) { "" }) ?: throw ToolException("Preencha \"${tool[i].label}\" com um número.")

    fun positive(i: Int): Double {
        val v = num(i)
        if (v <= 0) throw ToolException("\"${tool[i].label}\" precisa ser maior que zero.")
        return v
    }

    fun date(i: Int): LocalDate = Dates.parse(values.getOrElse(i) { "" })
        ?: throw ToolException("\"${tool[i].label}\": use o formato dia/mês/ano, por exemplo 25/12/2026.")
}

object Dates {
    private val fmt = DateTimeFormatter.ofPattern("dd/MM/uuuu")
    private val weekdays = mapOf(
        DayOfWeek.MONDAY to "segunda-feira", DayOfWeek.TUESDAY to "terça-feira", DayOfWeek.WEDNESDAY to "quarta-feira",
        DayOfWeek.THURSDAY to "quinta-feira", DayOfWeek.FRIDAY to "sexta-feira", DayOfWeek.SATURDAY to "sábado",
        DayOfWeek.SUNDAY to "domingo",
    )

    /** Aceita 25/12/2026, 25-12-2026, 25.12.2026 e 25122026. */
    fun parse(text: String): LocalDate? {
        val digits = text.trim().replace('-', '/').replace('.', '/')
        val norm = if (digits.all { it.isDigit() } && digits.length == 8) "${digits.take(2)}/${digits.substring(2, 4)}/${digits.drop(4)}" else digits
        val parts = norm.split('/')
        if (parts.size != 3 || parts.any { it.isEmpty() || !it.all(Char::isDigit) }) return null
        val (d, m, y) = parts.map { it.toInt() }
        return try { LocalDate.of(if (y < 100) 2000 + y else y, m, d) } catch (e: Exception) { null }
    }

    fun format(d: LocalDate): String = d.format(fmt)

    fun weekday(d: LocalDate): String = weekdays.getValue(d.dayOfWeek)

    /** Dias de segunda a sexta de [from] até [to] (inclui o primeiro, não inclui o último). */
    fun businessDays(from: LocalDate, to: LocalDate): Long {
        if (to <= from) return 0
        val total = ChronoUnit.DAYS.between(from, to)
        var count = (total / 7) * 5
        var d = from.plusDays((total / 7) * 7)
        while (d < to) {
            if (d.dayOfWeek != DayOfWeek.SATURDAY && d.dayOfWeek != DayOfWeek.SUNDAY) count++
            d = d.plusDays(1)
        }
        return count
    }
}

object Tools {

    /** Parcela fixa da Tabela Price: PV·i / (1 − (1+i)^−n). Com juros zero é só a divisão. */
    fun installment(value: Double, count: Int, monthlyRatePercent: Double): Double {
        val i = monthlyRatePercent / 100.0
        return if (i == 0.0) value / count else value * i / (1 - (1 + i).pow(-count))
    }

    fun bmiClass(bmi: Double): String = when {
        bmi < 18.5 -> "Abaixo do peso"
        bmi < 25.0 -> "Peso normal"
        bmi < 30.0 -> "Sobrepeso"
        bmi < 35.0 -> "Obesidade grau 1"
        bmi < 40.0 -> "Obesidade grau 2"
        else -> "Obesidade grau 3"
    }

    val all: List<Tool> = listOf(
        Tool(
            "🏷️", "Desconto", "Preço com desconto (ou acréscimo, com % negativa)",
            listOf(ToolField("Preço (R$)"), ToolField("Desconto (%)", "negativo = acréscimo", FieldKind.SIGNED)),
        ) { a ->
            val price = a.num(0)
            val pct = a.num(1)
            if (pct > 100) throw ToolException("O desconto não pode passar de 100%.")
            val off = price * pct / 100
            listOf("Valor do desconto" to Num.money(off), "Preço final" to Num.money(price - off))
        },
        Tool(
            "❓", "Quanto foi de desconto?", "Do preço original e do final, quantos % foi",
            listOf(ToolField("Preço original (R$)"), ToolField("Preço final (R$)")),
        ) { a ->
            val original = a.positive(0)
            val finalPrice = a.num(1)
            listOf(
                "Desconto" to Num.percent((original - finalPrice) / original * 100),
                "Economia" to Num.money(original - finalPrice),
            )
        },
        Tool(
            "💳", "Parcelas", "Valor da parcela, total e juros (Tabela Price)",
            listOf(ToolField("Valor (R$)"), ToolField("Nº de parcelas"), ToolField("Juros ao mês (%)", "0 se não tiver")),
        ) { a ->
            val value = a.positive(0)
            val n = a.positive(1)
            if (n != Math.floor(n) || n > 600) throw ToolException("Nº de parcelas: um número inteiro, até 600.")
            val rate = a.num(2)
            if (rate < 0) throw ToolException("Os juros não podem ser negativos.")
            // O banco cobra a parcela arredondada em centavos; o total é essa parcela × n.
            val pmt = Math.round(installment(value, n.toInt(), rate) * 100) / 100.0
            val total = pmt * n
            listOf("Parcela" to Num.money(pmt), "Total pago" to Num.money(total), "Total de juros" to Num.money(total - value))
        },
        Tool(
            "📦", "Lucro e margem", "Do custo e do preço de venda: lucro, margem e markup",
            listOf(ToolField("Custo (R$)"), ToolField("Preço de venda (R$)")),
        ) { a ->
            val cost = a.positive(0)
            val sale = a.positive(1)
            val profit = sale - cost
            listOf(
                "Lucro" to Num.money(profit),
                "Margem (sobre a venda)" to Num.percent(profit / sale * 100),
                "Markup (sobre o custo)" to Num.percent(profit / cost * 100),
            )
        },
        Tool(
            "🎯", "Preço pela margem", "Do custo e da margem que você quer: preço de venda",
            listOf(ToolField("Custo (R$)"), ToolField("Margem desejada (%)")),
        ) { a ->
            val cost = a.positive(0)
            val margin = a.num(1)
            if (margin >= 100 || margin < 0) throw ToolException("A margem precisa estar entre 0% e 99,99%.")
            val sale = cost / (1 - margin / 100)
            listOf("Preço de venda" to Num.money(sale), "Lucro" to Num.money(sale - cost))
        },
        Tool(
            "％", "X% de Y", "Quanto é uma porcentagem de um valor",
            listOf(ToolField("Porcentagem (%)"), ToolField("Valor")),
        ) { a ->
            listOf("Resultado" to Num.plain(a.num(0) / 100 * a.num(1)))
        },
        Tool(
            "➗", "X é quantos % de Y", "Que parte um valor é de outro",
            listOf(ToolField("Valor X"), ToolField("Valor Y")),
        ) { a ->
            val x = a.num(0)
            val y = a.num(1)
            if (y == 0.0) throw ToolException("Y não pode ser zero.")
            listOf("Porcentagem" to Num.percent(x / y * 100))
        },
        Tool(
            "📈", "Variação %", "De um valor para outro: subiu ou caiu quantos %",
            listOf(ToolField("Valor antigo", kind = FieldKind.SIGNED), ToolField("Valor novo", kind = FieldKind.SIGNED)),
        ) { a ->
            val old = a.num(0)
            val newer = a.num(1)
            if (old == 0.0) throw ToolException("O valor antigo não pode ser zero.")
            val change = (newer - old) / abs(old) * 100
            listOf(
                "Variação" to (if (change > 0) "+" else "") + Num.percent(change),
                "Diferença" to Num.plain(newer - old),
            )
        },
        Tool(
            "⚖️", "IMC", "Índice de massa corporal (informativo; não substitui avaliação médica)",
            listOf(ToolField("Peso (kg)"), ToolField("Altura (m ou cm)", "ex.: 1,75 ou 175")),
        ) { a ->
            val kg = a.positive(0)
            var h = a.positive(1)
            if (h > 3) h /= 100
            if (h < 0.5 || h > 2.8) throw ToolException("Altura fora do normal. Ex.: 1,75 ou 175.")
            val bmi = kg / (h * h)
            listOf("IMC" to Num.fmt(bmi, 1), "Faixa" to bmiClass(bmi))
        },
        Tool(
            "📅", "Entre datas", "Quantos dias, semanas e dias úteis entre duas datas",
            listOf(ToolField("Data inicial", "dd/mm/aaaa", FieldKind.DATE), ToolField("Data final", "dd/mm/aaaa", FieldKind.DATE)),
        ) { a ->
            var start = a.date(0)
            var end = a.date(1)
            val reversed = end < start
            if (reversed) { val t = start; start = end; end = t }
            val days = ChronoUnit.DAYS.between(start, end)
            val p = Period.between(start, end)
            listOf(
                "Dias" to days.toString() + if (reversed) " (datas invertidas)" else "",
                "Semanas" to "${days / 7} sem. e ${days % 7} d.",
                "Anos, meses e dias" to "${p.years} a, ${p.months} m, ${p.days} d",
                "Dias úteis (seg–sex)" to Dates.businessDays(start, end).toString(),
            )
        },
        Tool(
            "➕", "Somar dias a uma data", "Que data cai daqui a N dias (negativo = antes)",
            listOf(ToolField("Data", "dd/mm/aaaa", FieldKind.DATE), ToolField("Dias", "negativo = antes", FieldKind.SIGNED)),
        ) { a ->
            val date = a.date(0)
            val n = a.num(1)
            if (n != Math.floor(n) || abs(n) > 365_000) throw ToolException("Dias: um número inteiro.")
            val r = date.plusDays(n.toLong())
            listOf("Nova data" to Dates.format(r), "Dia da semana" to Dates.weekday(r))
        },
    )
}
