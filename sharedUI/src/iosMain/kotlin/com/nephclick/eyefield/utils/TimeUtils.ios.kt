package com.nephclick.eyefield.utils

import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSISO8601DateFormatter
import platform.Foundation.NSISO8601DateFormatWithFractionalSeconds
import platform.Foundation.NSISO8601DateFormatWithInternetDateTime
import platform.Foundation.NSTimeZone
import platform.Foundation.localTimeZone
import platform.Foundation.timeIntervalSince1970

actual fun getCurrentTimeMillis(): Long = (NSDate().timeIntervalSince1970 * 1000.0).toLong()

actual fun formatEpochToIsoDate(millis: Long): String {
    val date = NSDate(timeIntervalSinceReferenceDate = (millis / 1000.0) - 978307200.0)
    val formatter = NSDateFormatter()
    formatter.dateFormat = "yyyy-MM-dd"
    formatter.timeZone = NSTimeZone.localTimeZone
    return formatter.stringFromDate(date)
}

actual fun formatEpochToIsoTimestamp(millis: Long): String {
    val date = NSDate(timeIntervalSinceReferenceDate = (millis / 1000.0) - 978307200.0)
    val isoFormatter = NSISO8601DateFormatter().apply {
        formatOptions = NSISO8601DateFormatWithInternetDateTime
    }
    return isoFormatter.stringFromDate(date)
}

actual fun formatIsoToLocalDisplay(isoString: String?, relative: Boolean): String {
    if (isoString.isNullOrBlank()) return ""
    return try {
        val isoFormatter = NSISO8601DateFormatter().apply {
            formatOptions = NSISO8601DateFormatWithInternetDateTime or NSISO8601DateFormatWithFractionalSeconds
        }
        var date = isoFormatter.dateFromString(isoString)
        if (date == null) {
            isoFormatter.formatOptions = NSISO8601DateFormatWithInternetDateTime
            date = isoFormatter.dateFromString(isoString)
        }
        if (date == null) return isoString.take(16).replace("T", " ")

        val diffSec = NSDate().timeIntervalSince1970 - date.timeIntervalSince1970
        val diffMin = (diffSec / 60.0).toLong()
        val localFormatter = NSDateFormatter().apply {
            timeZone = NSTimeZone.localTimeZone
            dateFormat = if (diffSec < 86400.0) "HH:mm" else "d MMM, HH:mm"
        }
        if (relative && diffMin < 1) "Just now"
        else if (relative && diffMin < 60) "${diffMin}m ago"
        else localFormatter.stringFromDate(date)
    } catch (_: Exception) {
        isoString.take(16).replace("T", " ")
    }
}

actual fun parseIsoToEpochMillis(isoString: String?): Long {
    if (isoString.isNullOrBlank()) return 0L
    isoString.trim().toLongOrNull()?.let { return it }
    return try {
        val isoFormatter = NSISO8601DateFormatter().apply {
            formatOptions = NSISO8601DateFormatWithInternetDateTime or NSISO8601DateFormatWithFractionalSeconds
        }
        var date = isoFormatter.dateFromString(isoString)
        if (date == null) {
            isoFormatter.formatOptions = NSISO8601DateFormatWithInternetDateTime
            date = isoFormatter.dateFromString(isoString)
        }
        if (date != null) (date.timeIntervalSince1970 * 1000.0).toLong() else 0L
    } catch (_: Exception) {
        0L
    }
}
