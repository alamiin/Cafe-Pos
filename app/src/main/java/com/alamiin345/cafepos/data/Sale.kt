package com.alamiin345.cafepos.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.alamiin345.cafepos.core.Money
import com.alamiin345.cafepos.core.PricedOrder
import com.alamiin345.cafepos.core.businessDate
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import java.time.Instant

private const val TILL = "T1"

enum class PaymentType { CASH, CARD }

@Serializable
data class Payment(
    val type: PaymentType,
    val amountPoisha: Long,
    val receivedPoisha: Long = amountPoisha,
    val cardRef: String? = null,
    val authCode: String? = null,
) {
    val changePoisha: Long get() = receivedPoisha - amountPoisha
}

enum class UploadState { WAITING, SYNCED, FAILED }

@Entity(tableName = "sale", indices = [Index("receiptNo", unique = true), Index("businessDate")])
data class Sale(
    @PrimaryKey val id: String,
    val receiptNo: String,
    val businessDate: String,
    val paidAt: Instant,
    val order: PricedOrder,
    val payments: List<Payment>,
    @ColumnInfo(defaultValue = "0") val timeEstimated: Boolean = false,
    @ColumnInfo(defaultValue = "WAITING") val upload: UploadState = UploadState.WAITING,
    @ColumnInfo(defaultValue = "0") val attempts: Int = 0,
    val uploadError: String? = null,
    val serverOrderNo: String? = null,
)

data class PaymentState(val checkout: Checkout? = null, val finishedSale: Sale? = null)

@Dao
interface SaleDao {
    @Query("SELECT * FROM checkout WHERE id = 1")
    suspend fun loadCheckout(): Checkout?

    @Upsert
    suspend fun saveCheckout(checkout: Checkout)

    @Query("DELETE FROM checkout")
    suspend fun clearCheckout()

    @Query("DELETE FROM current_order")
    suspend fun clearCurrentOrder()

    @Query("SELECT * FROM sale WHERE businessDate = :date ORDER BY paidAt DESC")
    fun observeOn(date: String): Flow<List<Sale>>

    @Query("SELECT * FROM sale ORDER BY paidAt DESC")
    fun observeAll(): Flow<List<Sale>>

    @Query("SELECT id FROM sale WHERE upload = 'WAITING' ORDER BY rowid DESC LIMIT 1")
    fun observeNewestWaiting(): Flow<String?>

    @Query("SELECT * FROM sale WHERE upload = 'WAITING' ORDER BY rowid LIMIT 1")
    suspend fun nextToUpload(): Sale?

    @Query("UPDATE sale SET upload = :state, attempts = :attempts, uploadError = :error, serverOrderNo = :serverOrderNo WHERE id = :id")
    suspend fun saveUpload(id: String, state: UploadState, attempts: Int, error: String?, serverOrderNo: String?)

    @Query("UPDATE sale SET upload = 'WAITING', attempts = 0, uploadError = NULL WHERE id = :id AND upload = 'FAILED'")
    suspend fun retryUpload(id: String)

    @Query("SELECT COUNT(*) FROM sale WHERE businessDate = :date")
    suspend fun countOn(date: String): Int

    @Insert
    suspend fun insert(sale: Sale)

    @Transaction
    suspend fun reserveCard(order: PricedOrder, amountPoisha: Long): Checkout? {
        val checkout = loadCheckout() ?: Checkout.of(order)
        val wholeBdt = amountPoisha % Money.POISHA_PER_BDT == 0L
        if (checkout.unsettled != null || !wholeBdt || amountPoisha !in 1..checkout.remainingPoisha) return null

        val charge = CardCharge("${checkout.saleId}-C${checkout.cards.size + 1}", amountPoisha)
        return checkout.copy(cards = checkout.cards + charge).also { saveCheckout(it) }
    }

    @Transaction
    suspend fun settleCard(ref: String, result: CardResult, at: Instant, estimated: Boolean = false): PaymentState? {
        val checkout = loadCheckout() ?: return null
        if (checkout.unsettled?.ref != ref) return null

        val settled = checkout.settle(ref, result)
        saveCheckout(settled)
        return if (settled.remainingPoisha > 0) PaymentState(checkout = settled)
        else PaymentState(finishedSale = complete(settled, cash = null, at, estimated))
    }

    @Transaction
    suspend fun payCash(order: PricedOrder, receivedPoisha: Long, at: Instant, estimated: Boolean = false): Sale? {
        val checkout = loadCheckout() ?: Checkout.of(order)
        if (checkout.unsettled != null || receivedPoisha < checkout.remainingPoisha) return null
        return complete(checkout, Payment(PaymentType.CASH, checkout.remainingPoisha, receivedPoisha), at, estimated)
    }

    @Transaction
    suspend fun cancelCheckout(): Boolean {
        if (loadCheckout()?.canCancel == false) return false
        clearCheckout()
        return true
    }

    private suspend fun complete(checkout: Checkout, cash: Payment?, at: Instant, estimated: Boolean): Sale {
        val cards = checkout.approved.map { Payment(PaymentType.CARD, it.amountPoisha, cardRef = it.ref, authCode = it.authCode) }
        val payments = cards + listOfNotNull(cash)
        check(payments.sumOf { it.amountPoisha } == checkout.order.payablePoisha) { "Payments do not cover the order" }

        val date = at.businessDate().toString()
        val number = (countOn(date) + 1).toString().padStart(4, '0')
        val sale = Sale(checkout.saleId, "$TILL-${date.replace("-", "")}-$number", date, at, checkout.order, payments, estimated)
        insert(sale)
        clearCurrentOrder()
        clearCheckout()
        return sale
    }
}
