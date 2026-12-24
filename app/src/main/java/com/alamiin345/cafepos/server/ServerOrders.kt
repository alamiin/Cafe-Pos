package com.alamiin345.cafepos.server

import android.content.Context
import androidx.core.content.edit
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class ServerOrder(val number: String, val saleId: String, val receiptNo: String)

interface ServerOrderStore {
    fun load(): List<ServerOrder>
    fun save(orders: List<ServerOrder>)
}

class PrefsServerOrderStore(context: Context) : ServerOrderStore {
    private val prefs = context.getSharedPreferences("fake_server_orders", Context.MODE_PRIVATE)

    override fun load(): List<ServerOrder> = prefs.getString("orders", null)?.let { Json.decodeFromString(it) } ?: emptyList()

    override fun save(orders: List<ServerOrder>) = prefs.edit(commit = true) { putString("orders", Json.encodeToString(orders)) }
}
