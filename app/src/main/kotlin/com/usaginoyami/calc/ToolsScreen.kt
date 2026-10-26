package com.usaginoyami.calc

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.toMutableStateList
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.usaginoyami.theme.LocalUsagiPalette
import com.usaginoyami.theme.UsagiChip
import com.usaginoyami.theme.UsagiColors

private const val MENU = -2
private const val CONVERTER = -1

/** Ferramentas: conversor de unidades e calculadoras úteis (desconto, parcelas, margem, datas...). */
@Composable
fun ToolsScreen(onClose: () -> Unit) {
    var selected by rememberSaveable { mutableIntStateOf(MENU) }
    BackHandler { if (selected == MENU) onClose() else selected = MENU }

    Column(
        Modifier
            .fillMaxSize()
            .background(UsagiColors.Background)
            .systemBarsPadding()
            .padding(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            UsagiChip("‹ VOLTAR", { if (selected == MENU) onClose() else selected = MENU })
            Text(
                when (selected) {
                    MENU -> "Ferramentas"
                    CONVERTER -> "Conversor de unidades"
                    else -> Tools.all[selected].name
                },
                color = UsagiColors.Silver,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(top = 12.dp)) {
            when (selected) {
                MENU -> Menu(onPick = { selected = it })
                CONVERTER -> ConverterDetail()
                else -> ToolDetail(Tools.all[selected])
            }
        }
    }
}

@Composable
private fun Menu(onPick: (Int) -> Unit) {
    MenuRow("🔄", "Conversor de unidades", "Comprimento, massa, volume, área (alqueire!), temperatura, dados, tempo") { onPick(CONVERTER) }
    Tools.all.forEachIndexed { i, t -> MenuRow(t.icon, t.name, t.summary) { onPick(i) } }
}

@Composable
private fun MenuRow(icon: String, title: String, summary: String, onClick: () -> Unit) {
    val palette = LocalUsagiPalette.current
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(shape)
            .background(UsagiColors.Surface)
            .border(1.dp, palette.accent.copy(alpha = 0.4f), shape)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(icon, fontSize = 24.sp)
        Column {
            Text(title, color = UsagiColors.Silver, fontSize = 17.sp, fontWeight = FontWeight.Medium)
            Text(summary, color = UsagiColors.Silver.copy(alpha = 0.6f), fontSize = 12.sp)
        }
    }
}

@Composable
private fun Field(label: String, hint: String, kind: FieldKind, value: String, onChange: (String) -> Unit) {
    val palette = LocalUsagiPalette.current
    val shape = RoundedCornerShape(10.dp)
    Column(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        Text(label, color = UsagiColors.Silver.copy(alpha = 0.75f), fontSize = 13.sp, modifier = Modifier.padding(bottom = 4.dp))
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = TextStyle(color = UsagiColors.Silver, fontSize = 22.sp),
            cursorBrush = SolidColor(palette.glow),
            keyboardOptions = KeyboardOptions(keyboardType = if (kind == FieldKind.NUMBER) KeyboardType.Decimal else KeyboardType.Text),
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(UsagiColors.Surface)
                .border(1.dp, palette.accent.copy(alpha = 0.5f), shape)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty() && hint.isNotEmpty()) {
                        Text(hint, color = UsagiColors.Silver.copy(alpha = 0.35f), fontSize = 22.sp)
                    }
                    inner()
                }
            },
        )
    }
}

@Composable
private fun ResultRow(label: String, value: String) {
    val palette = LocalUsagiPalette.current
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .clickable {
                clipboard.setText(AnnotatedString(value))
                copied = true
            }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = UsagiColors.Silver.copy(alpha = 0.7f), fontSize = 14.sp)
            if (copied) Text("copiado", color = palette.glow, fontSize = 11.sp)
        }
        Text(value, color = palette.glow, fontSize = 24.sp, fontWeight = FontWeight.Bold)
    }
}

private val FieldsSaver = listSaver<SnapshotStateList<String>, String>(save = { it.toList() }, restore = { it.toMutableStateList() })

@Composable
private fun ToolDetail(tool: Tool) {
    val values = rememberSaveable(tool.name, saver = FieldsSaver) { List(tool.fields.size) { "" }.toMutableStateList() }

    Text(tool.summary, color = UsagiColors.Silver.copy(alpha = 0.6f), fontSize = 13.sp, modifier = Modifier.padding(bottom = 12.dp))
    tool.fields.forEachIndexed { i, f -> Field(f.label, f.hint, f.kind, values[i]) { values[i] = it } }

    if (values.all { it.isNotBlank() }) {
        // O cálculo fica fora do try: não dá para envolver chamadas @Composable com try/catch.
        var failure: String? = null
        var rows: List<Pair<String, String>> = emptyList()
        try {
            rows = tool.run(Args(tool.fields, values.toList()))
        } catch (e: ToolException) {
            failure = e.message.orEmpty()
        }
        if (failure != null) {
            Text(failure, color = LocalUsagiPalette.current.glow, fontSize = 15.sp)
        } else {
            rows.forEach { (label, value) -> ResultRow(label, value) }
            Text("Toque num resultado para copiar.", color = UsagiColors.Silver.copy(alpha = 0.4f), fontSize = 11.sp)
        }
    }
}

@Composable
private fun Pill(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalUsagiPalette.current
    val shape = RoundedCornerShape(20.dp)
    Text(
        label,
        color = if (selected) Color.White else UsagiColors.Silver,
        fontSize = 14.sp,
        modifier = Modifier
            .clip(shape)
            .background(if (selected) palette.accent else UsagiColors.Surface)
            .border(1.dp, palette.accent.copy(alpha = if (selected) 1f else 0.4f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

@Composable
private fun PillRow(content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
private fun ConverterDetail() {
    val palette = LocalUsagiPalette.current
    var cat by rememberSaveable { mutableIntStateOf(0) }
    var from by rememberSaveable(cat) { mutableIntStateOf(0) }
    var to by rememberSaveable(cat) { mutableIntStateOf(1) }
    var text by rememberSaveable { mutableStateOf("") }
    val category = Converter.categories[cat]

    PillRow {
        Converter.categories.forEachIndexed { i, c -> Pill("${c.icon} ${c.name}", i == cat) { cat = i } }
    }
    Field("Valor", "", FieldKind.SIGNED, text) { text = it }

    Text("De", color = UsagiColors.Silver.copy(alpha = 0.75f), fontSize = 13.sp, modifier = Modifier.padding(bottom = 4.dp))
    PillRow { category.units.forEachIndexed { i, u -> Pill(u.symbol, i == from) { from = i } } }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Para", color = UsagiColors.Silver.copy(alpha = 0.75f), fontSize = 13.sp, modifier = Modifier.padding(bottom = 4.dp))
        UsagiChip("⇄ TROCAR", { val t = from; from = to; to = t })
    }
    PillRow { category.units.forEachIndexed { i, u -> Pill(u.symbol, i == to) { to = i } } }

    val value = Num.parse(text)
    if (value != null) {
        val a = category.units[from]
        val b = category.units[to]
        val result = Converter.convert(value, a, b)
        if (result.isFinite()) {
            ResultRow("${Num.plain(value)} ${a.symbol} (${a.name}) =", "${Num.plain(result)} ${b.symbol}")
            Text("Toque no resultado para copiar.", color = palette.accent.copy(alpha = 0.6f), fontSize = 11.sp)
        }
    }
}
