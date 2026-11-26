package com.nephclick.eyefield.utils

expect fun getCurrentTimeMillis(): Long

expect fun formatEpochToIsoDate(millis: Long): String

/** Formats epoch milliseconds into a valid UTC ISO-8601 timestamp string (e.g. 2026-11-27T17:15:00Z). */
expect fun formatEpochToIsoTimestamp(millis: Long): String

/**
 * Converts a UTC ISO-8601 timestamp string from Supabase (e.g. 2026-11-26T10:15:30+00:00 or ...Z)
 * into the device's local timezone for display.
 * When [relative] is true, shows "Just now", "5m", "2h", "HH:mm", or "MMM d · HH:mm".
 * When [relative] is false, shows local "HH:mm" (if today) or "MMM d, HH:mm".
 */
expect fun formatIsoToLocalDisplay(isoString: String?, relative: Boolean = true): String

/** Parses an ISO-8601 UTC timestamp (or numeric epoch millis string) into epoch milliseconds, or 0L if invalid. */
expect fun parseIsoToEpochMillis(isoString: String?): Long
