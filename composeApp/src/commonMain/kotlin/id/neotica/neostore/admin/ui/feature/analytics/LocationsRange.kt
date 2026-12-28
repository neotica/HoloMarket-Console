package id.neotica.neostore.admin.ui.feature.analytics

import java.time.LocalDate

enum class LocationsRangePreset(val label: String) {
    ALL_TIME("All time"),
    LAST_7_DAYS("7 days"),
    LAST_30_DAYS("30 days"),
    LAST_90_DAYS("90 days"),
    CUSTOM("Custom");

    fun resolve(today: LocalDate): Pair<String?, String?> = when (this) {
        ALL_TIME, CUSTOM -> null to null
        LAST_7_DAYS -> today.minusDays(6).toString() to today.toString()
        LAST_30_DAYS -> today.minusDays(29).toString() to today.toString()
        LAST_90_DAYS -> today.minusDays(89).toString() to today.toString()
    }
}

internal fun parseCustomLocationsRange(fromText: String, toText: String): Result<Pair<String?, String?>> {
    val fromTrimmed = fromText.trim()
    val toTrimmed = toText.trim()
    if (fromTrimmed.isEmpty() && toTrimmed.isEmpty()) {
        return Result.failure(IllegalArgumentException("Enter a From or To date (YYYY-MM-DD)."))
    }
    val fromDate = if (fromTrimmed.isEmpty()) null else parseDateOrNull(fromTrimmed)
    if (fromTrimmed.isNotEmpty() && fromDate == null) {
        return Result.failure(IllegalArgumentException("Invalid From date. Use YYYY-MM-DD."))
    }
    val toDate = if (toTrimmed.isEmpty()) null else parseDateOrNull(toTrimmed)
    if (toTrimmed.isNotEmpty() && toDate == null) {
        return Result.failure(IllegalArgumentException("Invalid To date. Use YYYY-MM-DD."))
    }
    if (fromDate != null && toDate != null && fromDate > toDate) {
        return Result.failure(IllegalArgumentException("From date must be on or before To date."))
    }
    return Result.success(fromDate?.toString() to toDate?.toString())
}

private fun parseDateOrNull(text: String): LocalDate? = try {
    LocalDate.parse(text)
} catch (e: Exception) {
    null
}
