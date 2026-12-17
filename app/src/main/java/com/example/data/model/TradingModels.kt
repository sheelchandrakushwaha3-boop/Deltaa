package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val ADMIN_EMAIL = "indrashtraa@gmail.com"

fun isAdminEmail(email: String?): Boolean =
    email?.trim().equals(ADMIN_EMAIL, ignoreCase = true)

@Keep
@IgnoreExtraProperties
data class AdminPaymentConfig(
    val upiId: String = "",
    val upiPayeeName: String = "",
    val qrImageBase64: String? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class PositionSide {
    LONG,
    SHORT;

    companion object {
        fun safeValueOf(raw: String): PositionSide =
            entries.firstOrNull { it.name == raw } ?: LONG
    }
}

enum class PositionStatus {
    OPEN,
    CLOSED;

    companion object {
        fun safeValueOf(raw: String): PositionStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class OrderSide {
    BUY,
    SELL;

    companion object {
        fun safeValueOf(raw: String): OrderSide =
            entries.firstOrNull { it.name == raw } ?: BUY
    }
}

enum class OrderType {
    MARKET,
    LIMIT;

    companion object {
        fun safeValueOf(raw: String): OrderType =
            entries.firstOrNull { it.name == raw } ?: MARKET
    }
}

enum class OrderStatus {
    FILLED,
    OPEN,
    CANCELLED;

    companion object {
        fun safeValueOf(raw: String): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: FILLED
    }
}

enum class TransactionType {
    DEPOSIT,
    PAYOUT;

    companion object {
        fun safeValueOf(raw: String): TransactionType =
            entries.firstOrNull { it.name == raw } ?: DEPOSIT
    }
}

@Keep
@IgnoreExtraProperties
data class UserWallet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val cashBalance: Double = 0.0,
    val totalDeposited: Double = 0.0,
    val totalPayout: Double = 0.0,
    val upiId: String? = null,
    val upiPayeeName: String? = null,
    val qrImageBase64: String? = null,
    val downloadLink: String? = null,
    val kycEmail: String? = null,
    val kycPhone: String? = null,
    val kycAadhaarAttached: Boolean? = null,
    val kycLivePhotoAttached: Boolean? = null,
    val kycStatus: String? = null,
    val accountStatus: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Position(
    @DocumentId val id: String = "",
    val userId: String = "",
    val symbol: String = "",
    val baseAsset: String = "",
    val side: String = PositionSide.LONG.name,
    val quantity: Double = 0.0,
    val entryPrice: Double = 0.0,
    val leverage: Int = 1,
    val marginUsed: Double = 0.0,
    val status: String = PositionStatus.OPEN.name,
    val realizedPnl: Double = 0.0,
    val closePrice: Double? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun unrealizedPnl(markPrice: Double): Double {
        if (markPrice <= 0.0 || entryPrice <= 0.0) return 0.0
        val diff = if (PositionSide.safeValueOf(side) == PositionSide.LONG) {
            markPrice - entryPrice
        } else {
            entryPrice - markPrice
        }
        return diff * quantity
    }

    fun roePercent(markPrice: Double): Double {
        if (marginUsed <= 0.0) return 0.0
        return (unrealizedPnl(markPrice) / marginUsed) * 100.0
    }
}

@Keep
@IgnoreExtraProperties
data class TradeOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val symbol: String = "",
    val side: String = OrderSide.BUY.name,
    val orderType: String = OrderType.MARKET.name,
    val quantity: Double = 0.0,
    val price: Double = 0.0,
    val totalValue: Double = 0.0,
    val leverage: Int = 1,
    val fee: Double = 0.0,
    val realizedPnl: Double = 0.0,
    val status: String = OrderStatus.FILLED.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FundTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = TransactionType.DEPOSIT.name,
    val amount: Double = 0.0,
    val method: String = "",
    val destination: String = "",
    val referenceCode: String = "",
    val status: String = "COMPLETED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DepositRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clientName: String = "",
    val clientEmail: String = "",
    val clientPhone: String = "",
    val amount: Double = 0.0,
    val method: String = "",
    val destination: String = "",
    val referenceCode: String = "",
    val status: String = "PENDING",
    val creditedAmount: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
