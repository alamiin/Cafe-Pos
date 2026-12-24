package com.alamiin345.cafepos.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

interface DeviceTicks {
    fun elapsedMillis(): Long
    fun bootId(): Int
}

data class ClockAnchor(val serverMillis: Long, val elapsedMillis: Long, val bootId: Int, val estimated: Boolean = false) {
    fun rebooted(ticks: DeviceTicks) = bootId != ticks.bootId() || ticks.elapsedMillis() < elapsedMillis

    fun millisNow(ticks: DeviceTicks) =
        serverMillis + if (rebooted(ticks)) ticks.elapsedMillis() else ticks.elapsedMillis() - elapsedMillis
}

interface AnchorStore {
    fun load(): ClockAnchor?
    fun save(anchor: ClockAnchor)
}

enum class TimeStatus { UNKNOWN, ESTIMATED, EXACT }

class TrustedClock(private val ticks: DeviceTicks, private val store: AnchorStore) : Clock() {
    @Volatile private var anchor = store.load()
    private val _status = MutableStateFlow(currentStatus())
    val status: StateFlow<TimeStatus> = _status.asStateFlow()

    val isEstimated: Boolean get() = status.value == TimeStatus.ESTIMATED

    override fun instant(): Instant {
        val anchor = checkNotNull(anchor) { "The server has not been reached yet" }
        return Instant.ofEpochMilli(anchor.millisNow(ticks))
    }

    fun onServerTime(time: Instant, sentAt: Long, receivedAt: Long) =
        update(ClockAnchor(time.toEpochMilli(), sentAt + (receivedAt - sentAt) / 2, ticks.bootId()))

    fun checkpoint() {
        if (anchor == null) return
        update(ClockAnchor(millis(), ticks.elapsedMillis(), ticks.bootId(), estimated = currentStatus() == TimeStatus.ESTIMATED))
    }

    private fun update(new: ClockAnchor) {
        anchor = new
        store.save(new)
        _status.value = currentStatus()
    }

    private fun currentStatus(): TimeStatus {
        val anchor = anchor ?: return TimeStatus.UNKNOWN
        return if (anchor.estimated || anchor.rebooted(ticks)) TimeStatus.ESTIMATED else TimeStatus.EXACT
    }

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId): Clock = this
}
