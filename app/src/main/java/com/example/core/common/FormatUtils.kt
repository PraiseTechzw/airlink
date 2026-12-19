package com.example.core.common

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object FormatUtils {

    fun formatBytes(bytes: Long): String {
        if (bytes < 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var value = bytes.toDouble()
        var unitIdx = 0
        while (value >= 1024.0 && unitIdx < units.lastIndex) {
            value /= 1024.0
            unitIdx++
        }
        return if (unitIdx == 0) {
            "$bytes B"
        } else if (value >= 100.0) {
            String.format(Locale.US, "%.0f %s", value, units[unitIdx])
        } else {
            String.format(Locale.US, "%.1f %s", value, units[unitIdx])
        }
    }

    fun formatSpeed(bytesPerSecond: Double): String {
        if (bytesPerSecond <= 1.0) return "Measuring…"
        return "${formatBytes(bytesPerSecond.toLong())}/s"
    }

    fun formatEta(remainingBytes: Long, bytesPerSecond: Double): String {
        if (bytesPerSecond <= 1024.0 || remainingBytes <= 0L) return "Calculating…"
        val seconds = (remainingBytes / bytesPerSecond).toLong().coerceAtLeast(1L)
        return when {
            seconds < 60L -> "~ $seconds s left"
            seconds < 3600L -> {
                val m = seconds / 60L
                val s = seconds % 60L
                "~ ${m}m ${s}s left"
            }
            else -> {
                val h = seconds / 3600L
                val m = (seconds % 3600L) / 60L
                "~ ${h}h ${m}m left"
            }
        }
    }

    fun formatTime(timestampMillis: Long): String {
        val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
        return sdf.format(Date(timestampMillis))
    }

    fun formatDateGroup(timestampMillis: Long): String {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        return when {
            now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
                now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR) -> "Today"
            now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
                now.get(Calendar.DAY_OF_YEAR) - target.get(Calendar.DAY_OF_YEAR) == 1 -> "Yesterday"
            else -> SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(timestampMillis))
        }
    }

    fun rssiToBars(rssi: Int?): Int {
        if (rssi == null) return 0
        return when {
            rssi >= -55 -> 4
            rssi >= -67 -> 3
            rssi >= -80 -> 2
            rssi >= -95 -> 1
            else -> 0
        }
    }

    fun sanitizeFileName(raw: String): String {
        val base = raw.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[\\r\\n\\t:*?\"<>|]"), "_")
            .trim('.', ' ')
        if (base.isEmpty() || base == "." || base == "..") {
            return "airlink_file_${System.currentTimeMillis()}"
        }
        return base.take(180)
    }

    /**
     * Sanitizes a nested folder relative path for safe cross-platform folder transfer.
     * Strips drive prefixes, leading slashes, backslashes, control chars, and `..` segments
     * to strictly prevent directory traversal attacks on Android and Linux.
     */
    fun sanitizeRelativePath(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val normalized = raw
            .replace('\\', '/')
            .replace(Regex("[\\r\\n\\t\\u0000]"), "")
            .trim()
            .trimStart('/')
        val cleanSegments = normalized.split('/')
            .map { seg ->
                seg.replace(Regex("[:*?\"<>|]"), "_").trim('.', ' ')
            }
            .filter { it.isNotEmpty() && it != "." && it != ".." }
            .take(16)
        return if (cleanSegments.isEmpty()) null else cleanSegments.joinToString("/").take(400)
    }

    /**
     * Strips CR/LF and control characters from HTTP header values (prevents response splitting).
     */
    fun sanitizeHeaderValue(raw: String, fallback: String = "application/octet-stream"): String {
        val clean = raw.replace(Regex("[\\r\\n\\u0000]"), "").trim()
        return if (clean.isEmpty()) fallback else clean.take(128)
    }

    /**
     * Extracts and validates the first http/https URL from shared clipboard or message text.
     */
    fun extractFirstValidUrl(text: String): String? {
        val match = Regex("https?://[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+", RegexOption.IGNORE_CASE)
            .find(text.trim())
            ?.value
            ?.trimEnd('.', ',', ')', ']')
        return match?.takeIf { it.length in 10..2048 }
    }

    fun greetingForCurrentHour(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            in 17..21 -> "Good Evening"
            else -> "Hello"
        }
    }

    fun countdownText(expiryMillis: Long, nowMillis: Long): String {
        val diff = ((expiryMillis - nowMillis) / 1000L).coerceAtLeast(0L)
        val m = diff / 60L
        val s = diff % 60L
        return String.format(Locale.US, "%d:%02d", m, abs(s))
    }
}
