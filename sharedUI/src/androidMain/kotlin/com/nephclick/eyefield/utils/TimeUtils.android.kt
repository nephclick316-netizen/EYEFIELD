package com.nephclick.eyefield.utils

import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

actual fun getCurrentTimeMillis(): Long = System.currentTimeMillis()

actual fun formatEpochToIsoDate(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .toLocalDate()
        .format(DateTimeFormatter.ISO_LOCAL_DATE)

actual fun formatEpochToIsoTimestamp(millis: Long): String =
    DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochMilli(millis))

actual fun formatIsoToLocalDisplay(isoString: String?, relative: Boolean): String {
    if (isoString.isNullOrBlank()) return ""
    return try {
        val cleaned = isoString.trim().replace(" ", "T")
        val instant = try {
            Instant.parse(cleaned)
        } catch (_: Exception) {
            try {
                OffsetDateTime.parse(cleaned).toInstant()
            } catch (_: Exception) {
                // Fallback for ISO without timezone offset (assume UTC from Supabase)
                LocalDateTime.parse(cleaned.take(19)).toInstant(ZoneOffset.UTC)
            }
        }
        val zone = ZoneId.systemDefault()
        val localZdt = instant.atZone(zone)
        val nowZdt = Instant.now().atZone(zone)
        val locale = Locale.getDefault()
        val isFr = locale.language.lowercase().startsWith("fr")

        if (relative) {
            val minutes = ChronoUnit.MINUTES.between(instant, Instant.now())
            val hours = ChronoUnit.HOURS.between(instant, Instant.now())
            when {
                minutes < 1 -> if (isFr) "À l'instant" else "Just now"
                minutes < 60 -> if (isFr) "Il y a ${minutes}m" else "${minutes}m ago"
                hours < 24 && localZdt.toLocalDate() == nowZdt.toLocalDate() ->
                    localZdt.format(DateTimeFormatter.ofPattern("HH:mm", locale))
                localZdt.year == nowZdt.year ->
                    localZdt.format(DateTimeFormatter.ofPattern("d MMM · HH:mm", locale))
                else ->
                    localZdt.format(DateTimeFormatter.ofPattern("d MMM yyyy", locale))
            }
        } else {
            if (localZdt.toLocalDate() == nowZdt.toLocalDate()) {
                localZdt.format(DateTimeFormatter.ofPattern("HH:mm", locale))
            } else if (localZdt.year == nowZdt.year) {
                localZdt.format(DateTimeFormatter.ofPattern("d MMM, HH:mm", locale))
            } else {
                localZdt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", locale))
            }
        }
    } catch (_: Exception) {
        if (isoString.length >= 16 && isoString.contains("T")) {
            isoString.substringAfter("T").take(5)
        } else {
            isoString.take(10)
        }
    }
}

actual fun parseIsoToEpochMillis(isoString: String?): Long {
    if (isoString.isNullOrBlank()) return 0L
    isoString.trim().toLongOrNull()?.let { return it }
    return try {
        val cleaned = isoString.trim().replace(" ", "T")
        try {
            Instant.parse(cleaned).toEpochMilli()
        } catch (_: Exception) {
            try {
                OffsetDateTime.parse(cleaned).toInstant().toEpochMilli()
            } catch (_: Exception) {
                LocalDateTime.parse(cleaned.take(19)).toInstant(ZoneOffset.UTC).toEpochMilli()
            }
        }
    } catch (_: Exception) {
        0L
    }
}
