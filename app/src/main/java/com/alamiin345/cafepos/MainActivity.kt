package com.alamiin345.cafepos

import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.alamiin345.cafepos.data.Checkout
import com.alamiin345.cafepos.data.ServerTime
import com.alamiin345.cafepos.data.TimeStatus
import com.alamiin345.cafepos.data.TrustedClock
import com.alamiin345.cafepos.data.UploadQueue
import com.alamiin345.cafepos.data.summarise
import com.alamiin345.cafepos.server.FakeCafeServer
import com.alamiin345.cafepos.ui.AppTab
import com.alamiin345.cafepos.ui.AppTabs
import com.alamiin345.cafepos.ui.payment.DoneScreen
import com.alamiin345.cafepos.ui.payment.PaymentScreen
import com.alamiin345.cafepos.ui.sales.OrdersScreen
import com.alamiin345.cafepos.ui.sales.SalesViewModel
import com.alamiin345.cafepos.ui.sales.SummaryScreen
import com.alamiin345.cafepos.ui.sell.ItemSheet
import com.alamiin345.cafepos.ui.sell.OrderScreen
import com.alamiin345.cafepos.ui.sell.SellScreen
import com.alamiin345.cafepos.ui.sell.SellState
import com.alamiin345.cafepos.ui.sell.SellStep
import com.alamiin345.cafepos.ui.sell.SellViewModel
import com.alamiin345.cafepos.ui.tests.TestsScreen
import com.alamiin345.cafepos.ui.theme.Amber
import com.alamiin345.cafepos.ui.theme.CafePosTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var clock: TrustedClock
    @Inject lateinit var serverTime: ServerTime
    @Inject lateinit var server: FakeCafeServer
    @Inject lateinit var uploads: UploadQueue

    private val sell: SellViewModel by viewModels()
    private val sales: SalesViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val lightBars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = lightBars, navigationBarStyle = lightBars)
        if (savedInstanceState == null) uploads.uploadNow()
        lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) { serverTime.keepFresh() } }
        setContent {
            CafePosTheme {
                Surface(Modifier.fillMaxSize()) {
                    val time by clock.status.collectAsStateWithLifecycle()
                    if (time == TimeStatus.UNKNOWN) Connecting() else Till(time)
                }
            }
        }
    }

    @Composable
    private fun Connecting() = Column(Modifier.safeDrawingPadding().padding(16.dp), Arrangement.spacedBy(16.dp)) {
        Text("Getting the time from the server. The first start needs a connection.")
        LinearProgressIndicator(Modifier.fillMaxWidth())
    }

    @Composable
    private fun Till(time: TimeStatus) {
        val state by sell.state.collectAsStateWithLifecycle()
        LaunchedEffect(Unit) {
            while (true) {
                sell.reprice()
                delay(1.seconds)
            }
        }
        if (!state.loading) App(state, time)
        state.editor?.let {
            ItemSheet(it, state.catalog, onChange = sell::edit, onClose = sell::closeEditor, onAdd = sell::addToOrder)
        }
    }

    @Composable
    private fun App(state: SellState, time: TimeStatus) {
        var tab by rememberSaveable { mutableStateOf(AppTab.SELL) }
        BackHandler(enabled = tab != AppTab.SELL) { tab = AppTab.SELL }
        val debug = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        val tabs = AppTab.entries.filter { it != AppTab.TESTS || debug }
        Column(Modifier.safeDrawingPadding()) {
            if (time == TimeStatus.ESTIMATED) {
                Text("The phone restarted. The time is an estimate until the server answers.", Modifier.padding(16.dp, 8.dp), color = Amber)
            }
            Box(Modifier.weight(1f)) {
                when (tab) {
                    AppTab.SELL -> Sell(state)
                    AppTab.TESTS -> TestsScreen(server, clock, serverTime, uploads::uploadNow)
                    else -> Sales(tab)
                }
            }
            if (tab != AppTab.SELL || state.atMenu) AppTabs(tabs, tab) {
                if (tab == AppTab.SELL || tab == AppTab.TESTS) sales.showToday()
                tab = it
            }
        }
    }

    @Composable
    private fun Sales(tab: AppTab) {
        val state by sales.state.collectAsStateWithLifecycle()
        if (tab == AppTab.ORDERS) OrdersScreen(state.allSales, sales::retryUpload)
        else SummaryScreen(state.day, summarise(state.sales), sales::show, sales::showToday)
    }

    @Composable
    private fun Sell(state: SellState) {
        val sale = state.finishedSale
        val checkout = state.checkout ?: state.quote?.takeIf { state.step == SellStep.PAYMENT }?.let { Checkout("", it) }
        when {
            sale != null -> DoneScreen(sale, sell::newSale)
            checkout != null -> PaymentScreen(
                checkout, state.saving, state.paymentError, onCash = sell::payCash, onCard = sell::chargeCard,
                onCheckAgain = sell::checkCardAgain, onResolve = sell::resolveCard, onBack = sell::leavePayment,
            )
            state.step == SellStep.ORDER ->
                OrderScreen(state, sell::changeQuantity, sell::applyCoupon, sell::openPayment, sell::openMenu)
            else -> SellScreen(state, sell::pick, sell::openOrder)
        }
    }
}
