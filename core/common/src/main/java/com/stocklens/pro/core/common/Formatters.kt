package com.stocklens.pro.core.common

import com.stocklens.pro.core.model.MarketSessionStatus
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val inrFormat = DecimalFormat("#,##,##0.00")
    private val intFormat = DecimalFormat("#,##,##0")
    private val dateTimeFormat = SimpleDateFormat("dd MMM, HH:mm", Locale.ENGLISH)
    private val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)

    fun formatPrice(value: Double?, symbolPrefix: String = "₹"): String {
        if (value == null || value.isNaN() || value.isInfinite()) return "—"
        return "$symbolPrefix${inrFormat.format(value)}"
    }

    fun formatBigDecimalInr(value: BigDecimal?): String {
        if (value == null) return "—"
        val scaled = value.setScale(2, RoundingMode.HALF_UP)
        val sign = if (scaled < BigDecimal.ZERO) "-" else ""
        return "$sign₹${inrFormat.format(scaled.abs().toDouble())}"
    }

    fun formatNumber(value: Double?, decimals: Int = 2): String {
        if (value == null || value.isNaN() || value.isInfinite()) return "—"
        return "%.${decimals}f".format(Locale.ENGLISH, value)
    }

    fun formatPercent(value: Double?, showPlus: Boolean = true): String {
        if (value == null || value.isNaN() || value.isInfinite()) return "—"
        val sign = if (showPlus && value > 0) "+" else ""
        return "$sign${"%.2f".format(Locale.ENGLISH, value)}%"
    }

    fun formatSignedChange(value: Double?): String {
        if (value == null || value.isNaN() || value.isInfinite()) return "—"
        val sign = if (value > 0) "+" else ""
        return "$sign${"%.2f".format(Locale.ENGLISH, value)}"
    }

    fun formatMarketCapCr(valueCr: Double?): String {
        if (valueCr == null || valueCr.isNaN()) return "—"
        return when {
            abs(valueCr) >= 100_000 -> "₹${"%.2f".format(Locale.ENGLISH, valueCr / 100_000)} L Cr"
            abs(valueCr) >= 1_000 -> "₹${intFormat.format(valueCr.toLong())} Cr"
            else -> "₹${"%.1f".format(Locale.ENGLISH, valueCr)} Cr"
        }
    }

    fun formatVolume(volume: Long): String {
        return when {
            volume >= 10_000_000L -> "${"%.2f".format(Locale.ENGLISH, volume / 10_000_000.0)} Cr"
            volume >= 100_000L -> "${"%.2f".format(Locale.ENGLISH, volume / 100_000.0)} L"
            volume >= 1_000L -> "${"%.1f".format(Locale.ENGLISH, volume / 1_000.0)} K"
            else -> volume.toString()
        }
    }

    fun formatTimestamp(epochMillis: Long): String {
        if (epochMillis <= 0L) return "Snapshot"
        return dateTimeFormat.format(Date(epochMillis))
    }

    fun formatDate(epochMillis: Long): String {
        if (epochMillis <= 0L) return "—"
        return dateFormat.format(Date(epochMillis))
    }
}

object MarketSessionUtil {
    private val istZone = ZoneId.of("Asia/Kolkata")
    private val knownHolidays2026 = setOf(
        "2026-01-26", "2026-03-04", "2026-03-26", "2026-04-03",
        "2026-05-01", "2026-08-15", "2026-10-02", "2026-10-20",
        "2026-11-08", "2026-12-25"
    )

    fun currentNseSession(nowMillis: Long = System.currentTimeMillis()): MarketSessionStatus {
        val zdt = ZonedDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), istZone)
        val dateStr = zdt.toLocalDate().toString()
        if (dateStr in knownHolidays2026) return MarketSessionStatus.HOLIDAY
        if (zdt.dayOfWeek == DayOfWeek.SATURDAY || zdt.dayOfWeek == DayOfWeek.SUNDAY) {
            return MarketSessionStatus.CLOSED
        }
        val t = zdt.toLocalTime()
        return when {
            t >= LocalTime.of(9, 0) && t < LocalTime.of(9, 15) -> MarketSessionStatus.PRE_OPEN
            t >= LocalTime.of(9, 15) && t <= LocalTime.of(15, 30) -> MarketSessionStatus.OPEN
            t > LocalTime.of(15, 30) && t <= LocalTime.of(16, 0) -> MarketSessionStatus.POST_CLOSE
            else -> MarketSessionStatus.CLOSED
        }
    }
}

sealed class AppResult<out T> {
    data class Success<T>(val data: T, val isFromCache: Boolean = false) : AppResult<T>()
    data class Error(val message: String, val cause: Throwable? = null) : AppResult<Nothing>()
}

fun Double.roundTo(decimals: Int): Double {
    if (this.isNaN() || this.isInfinite()) return 0.0
    return BigDecimal.valueOf(this).setScale(decimals, RoundingMode.HALF_UP).toDouble()
}

fun String.escapeCsv(): String {
    return if (contains(",") || contains("\"") || contains("\n")) {
        "\"" + replace("\"", "\"\"") + "\""
    } else {
        this
    }
}
