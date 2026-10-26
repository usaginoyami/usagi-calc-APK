package com.usaginoyami.calc

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.usaginoyami.theme.UsagiPalettes
import com.usaginoyami.theme.UsagiTheme

class MainActivity : ComponentActivity() {
    private lateinit var store: CalcStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        store = CalcStore(this)
        setContent {
            var paletteIndex by rememberSaveable { mutableIntStateOf(store.paletteIndex.coerceIn(0, UsagiPalettes.all.size - 1)) }
            UsagiTheme(palette = UsagiPalettes.all[paletteIndex]) {
                CalcScreen(onCyclePalette = {
                    paletteIndex = (paletteIndex + 1) % UsagiPalettes.all.size
                    store.paletteIndex = paletteIndex
                })
            }
        }
    }
}
