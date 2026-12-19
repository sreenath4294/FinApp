package com.project.finapp.data.model

enum class AssetKind(val key: String, val label: String) {
    FD("fd", "Fixed deposit"),
    GOLD("gold", "Gold"),
    REAL_ESTATE("real_estate", "Real estate"),
    VEHICLE("vehicle", "Vehicle"),
    OTHER("other", "Other");

    companion object {
        fun fromKey(k: String?): AssetKind = entries.firstOrNull { it.key == k } ?: OTHER
    }
}

data class Asset(
    val id: String,
    val name: String,
    val kind: AssetKind,
    // Estimated current value, added to net worth
    val estimatedValue: Double,
    val valuedOnEpochDay: Long
)