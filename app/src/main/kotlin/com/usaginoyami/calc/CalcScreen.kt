package com.usaginoyami.calc

import android.content.res.Configuration
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.usaginoyami.theme.LocalUsagiPalette
import com.usaginoyami.theme.UsagiChip
import com.usaginoyami.theme.UsagiColors
import com.usaginoyami.theme.UsagiKey

private val basicRows = listOf(
    listOf("C", "( )", "%", "÷"),
    listOf("7", "8", "9", "×"),
    listOf("4", "5", "6", "−"),
    listOf("1", "2", "3", "+"),
    listOf("0", ".", "⌫", "="),
)

private val scientificRows = listOf(
    listOf("sin", "cos", "tan", "π"),
    listOf("log", "ln", "√", "^"),
    listOf("asin", "acos", "atan", "!"),
)

/** Texto lido pelo TalkBack para as teclas que não são só um número. */
private val keyDescriptions = mapOf(
    "C" to "Limpar", "⌫" to "Apagar", "=" to "Igual", "( )" to "Parênteses", "%" to "Porcentagem",
    "÷" to "Dividir", "×" to "Multiplicar", "−" to "Subtrair", "+" to "Somar", "." to "Vírgula",
    "π" to "Pi", "√" to "Raiz quadrada", "^" to "Elevado a", "!" to "Fatorial",
    "sin" to "Seno", "cos" to "Cosseno", "tan" to "Tangente",
    "asin" to "Arco seno", "acos" to "Arco cosseno", "atan" to "Arco tangente",
    "log" to "Logaritmo de base 10", "ln" to "Logaritmo natural",
)

private fun handleKey(vm: CalcViewModel, key: String) {
    when (key) {
        "C" -> vm.clear()
        "⌫" -> vm.backspace()
        "=" -> vm.calculate()
        "( )" -> vm.parenthesis()
        "sin", "cos", "tan", "asin", "acos", "atan", "log", "ln", "√" -> vm.input("$key(")
        else -> vm.input(key)
    }
}

@Composable
fun CalcScreen(onCyclePalette: () -> Unit, vm: CalcViewModel = viewModel()) {
    var showHistory by remember { mutableStateOf(false) }
    var showTools by rememberSaveable { mutableStateOf(false) }

    if (showTools) {
        ToolsScreen(onClose = { showTools = false })
        return
    }

    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val onHistory = { showHistory = true }
    val onTools = { showTools = true }

    if (landscape) {
        // Deitado: visor e barra à esquerda, teclado ocupando toda a altura à direita.
        Row(
            Modifier
                .fillMaxSize()
                .background(UsagiColors.Background)
                .systemBarsPadding()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(0.42f).fillMaxHeight()) {
                TopBar(vm, onCyclePalette, onHistory, onTools)
                Display(vm, Modifier.weight(1f).fillMaxWidth())
            }
            KeyRows(
                rows = if (vm.scientific) scientificRows + basicRows else basicRows,
                vm = vm,
                modifier = Modifier.weight(0.58f).fillMaxHeight(),
                fillHeight = true,
            )
        }
    } else {
        Column(
            Modifier
                .fillMaxSize()
                .background(UsagiColors.Background)
                .systemBarsPadding()
                .padding(12.dp),
        ) {
            TopBar(vm, onCyclePalette, onHistory, onTools)
            Display(vm, Modifier.weight(1f).fillMaxWidth())
            AnimatedVisibility(visible = vm.scientific) {
                KeyRows(scientificRows, vm)
            }
            KeyRows(basicRows, vm)
        }
    }

    if (showHistory) {
        HistoryDialog(vm, onDismiss = { showHistory = false })
    }
}

@Composable
private fun TopBar(vm: CalcViewModel, onCyclePalette: () -> Unit, onHistory: () -> Unit, onTools: () -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        UsagiChip("HIST", onHistory)
        UsagiChip("FERR.", onTools)
        UsagiChip(if (vm.scientific) "BÁSICA" else "CIENT.", { vm.toggleScientific() })
        UsagiChip(vm.angle.name, { vm.toggleAngle() })
        UsagiChip("TEMA", onCyclePalette)
    }
}

/** Fonte que diminui conforme a conta cresce, para não cortar o que foi digitado. */
private fun expressionFontSize(length: Int) = when {
    length <= 9 -> 40.sp
    length <= 13 -> 32.sp
    length <= 19 -> 26.sp
    else -> 20.sp
}

@Composable
private fun Display(vm: CalcViewModel, modifier: Modifier = Modifier) {
    val palette = LocalUsagiPalette.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    // O que o toque copia: o resultado (prévia) ou, se não há prévia, a própria expressão.
    val toCopy = if (vm.error == null) vm.preview.ifEmpty { vm.expression } else ""
    Box(modifier) {
        Image(
            painter = painterResource(R.drawable.mascote_usaginoyami),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight(0.9f)
                .alpha(0.25f),
            contentScale = ContentScale.Fit,
        )
        Column(
            Modifier
                .align(Alignment.BottomEnd)
                .clip(RoundedCornerShape(12.dp))
                .clickable(enabled = toCopy.isNotEmpty()) {
                    clipboard.setText(AnnotatedString(toCopy))
                    Toast.makeText(context, "Copiado: $toCopy", Toast.LENGTH_SHORT).show()
                }
                .padding(8.dp),
            horizontalAlignment = Alignment.End,
        ) {
            Text(
                text = vm.expression.ifEmpty { "0" },
                color = UsagiColors.Silver,
                fontSize = expressionFontSize(vm.expression.length),
                textAlign = TextAlign.End,
                maxLines = 3,
            )
            Text(
                text = vm.error ?: vm.preview,
                color = if (vm.error != null) palette.glow else palette.accent,
                fontSize = 28.sp,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun KeyRows(
    rows: List<List<String>>,
    vm: CalcViewModel,
    modifier: Modifier = Modifier,
    fillHeight: Boolean = false,
) {
    Column(modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(
                if (fillHeight) Modifier.weight(1f).fillMaxWidth() else Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { key ->
                    UsagiKey(
                        label = key,
                        onClick = { handleKey(vm, key) },
                        filled = key == "=",
                        description = keyDescriptions[key],
                        modifier = Modifier
                            .weight(1f)
                            .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier.height(64.dp)),
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryDialog(vm: CalcViewModel, onDismiss: () -> Unit) {
    val palette = LocalUsagiPalette.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(UsagiColors.Surface)
                .padding(16.dp),
        ) {
            Text("Histórico", color = UsagiColors.Silver, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            if (vm.history.isEmpty()) {
                Text(
                    "Nada por aqui ainda.",
                    color = UsagiColors.Silver.copy(alpha = 0.6f),
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
            LazyColumn(Modifier.heightIn(max = 360.dp)) {
                items(vm.history) { item ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                vm.reuse(item)
                                onDismiss()
                            }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text(item.expression, color = UsagiColors.Silver.copy(alpha = 0.7f), fontSize = 16.sp)
                        Text("= ${item.result}", color = palette.accent, fontSize = 22.sp)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                UsagiChip("LIMPAR", { vm.clearHistory() })
                UsagiChip("FECHAR", onDismiss)
            }
        }
    }
}
