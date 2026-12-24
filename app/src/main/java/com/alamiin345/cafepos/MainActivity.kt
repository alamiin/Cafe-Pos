package com.alamiin345.cafepos

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alamiin345.cafepos.ui.sell.SellScreen
import com.alamiin345.cafepos.ui.sell.SellViewModel
import com.alamiin345.cafepos.ui.theme.CafePosTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val sell: SellViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val lightBars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = lightBars, navigationBarStyle = lightBars)
        setContent {
            CafePosTheme {
                Surface(Modifier.fillMaxSize()) {
                    val state by sell.state.collectAsStateWithLifecycle()
                    SellScreen(state, sell::pick, Modifier.safeDrawingPadding())
                }
            }
        }
    }
}
