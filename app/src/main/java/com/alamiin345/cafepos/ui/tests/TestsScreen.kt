package com.alamiin345.cafepos.ui.tests

import android.os.Process
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.alamiin345.cafepos.core.BUSINESS_ZONE
import com.alamiin345.cafepos.core.dhaka
import com.alamiin345.cafepos.data.ServerTime
import com.alamiin345.cafepos.data.TrustedClock
import com.alamiin345.cafepos.server.FakeCafeServer
import com.alamiin345.cafepos.ui.common.AmountRow
import com.alamiin345.cafepos.ui.common.AppCard
import com.alamiin345.cafepos.ui.common.OtherButton
import com.alamiin345.cafepos.ui.common.ScreenColumn
import com.alamiin345.cafepos.ui.common.ScreenTitle
import com.alamiin345.cafepos.ui.theme.InkMuted
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.format.DateTimeFormatter

private val TIME = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm:ss").withZone(BUSINESS_ZONE)

@Composable
fun TestsScreen(server: FakeCafeServer, clock: TrustedClock, serverTime: ServerTime, onOnline: () -> Unit) {
    val scope = rememberCoroutineScope()
    val offline by server.offline.collectAsState()
    val failUploads by server.failUploads.collectAsState()
    val orders by server.orders.collectAsState()
    val now by produceState(clock.instant()) {
        while (true) {
            value = clock.instant()
            delay(200)
        }
    }
    fun setTime(time: Instant) {
        server.setTime(time)
        scope.launch { while (!serverTime.refresh() && !server.offline.value) delay(300) }
    }

    ScreenColumn {
        ScreenTitle("Fake server")
        AppCard {
            AmountRow("App time", TIME.format(now), style = MaterialTheme.typography.titleMedium)
            AmountRow("Phone time", TIME.format(Instant.ofEpochMilli(System.currentTimeMillis())))
            AmountRow("Status", clock.status.collectAsState().value.name.lowercase())
        }
        AppCard {
            Text("Set the server's time", color = InkMuted)
            listOf("2026-11-20T09:00:00", "2026-11-20T15:30:00", "2026-11-20T16:59:50", "2026-11-30T23:59:50").forEach {
                OtherButton(TIME.format(dhaka(it)), Modifier.fillMaxWidth()) { setTime(dhaka(it)) }
            }
            OtherButton("Same as the phone", Modifier.fillMaxWidth()) { setTime(Instant.now()) }
        }
        AppCard {
            Toggle("Server offline", offline) {
                server.offline.value = it
                if (!it) onOnline()
            }
            Toggle("Every upload fails", failUploads) { server.failUploads.value = it }
            OtherButton("Close the app after the next upload", Modifier.fillMaxWidth()) {
                server.afterNextSave = { Process.killProcess(Process.myPid()) }
            }
        }
        AppCard {
            Text("Orders on the server: ${orders.size}", color = InkMuted)
            orders.takeLast(10).forEach { AmountRow(it.receiptNo, it.number) }
        }
    }
}

@Composable
private fun Toggle(text: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(text)
        Switch(on, onChange)
    }
}
