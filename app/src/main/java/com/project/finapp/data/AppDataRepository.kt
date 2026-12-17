package com.project.finapp.data

import com.project.finapp.config.DEFAULT_CATEGORIES
import com.project.finapp.config.DEFAULT_CURRENCY
import com.project.finapp.config.DEFAULT_FORECAST_PERIOD
import com.project.finapp.data.local.KeyValue
import com.project.finapp.data.local.KeyValueDao
import com.project.finapp.data.model.Category
import com.project.finapp.data.model.Direction
import com.project.finapp.data.model.Profile
import com.project.finapp.data.model.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

data class AppState(
    val loaded: Boolean = false,
    val onboarded: Boolean = false,
    val profile: Profile = Profile(),
    val currency: String = DEFAULT_CURRENCY,
    // "7", "30", "60", "90", "WEEK" or "MONTH"
    val forecastPeriodKey: String = DEFAULT_FORECAST_PERIOD,
    val types: List<TransactionType> = TransactionType.DEFAULTS,
    val categories: List<Category> = DEFAULT_CATEGORIES,
    val appLockEnabled: Boolean = false
)

class AppDataRepository(private val dao: KeyValueDao) {

    fun observeState(): Flow<AppState> = dao.observeAll().map { rows ->
        val map = rows.associate { it.key to it.value }
        val profile = Profile(
            name = map[KEY_NAME].orEmpty(),
            gender = map[KEY_GENDER].orEmpty()
        )
        AppState(
            loaded = true,
            onboarded = map[KEY_ONBOARDED]?.toBooleanStrictOrNull() ?: profile.name.isNotBlank(),
            profile = profile,
            currency = map[KEY_CURRENCY] ?: DEFAULT_CURRENCY,
            // Older installs stored a number of days, which matches the 7/30/60/90 keys
            forecastPeriodKey = map[KEY_FORECAST_PERIOD]
                ?: map[KEY_FORECAST_DAYS]
                ?: DEFAULT_FORECAST_PERIOD,
            types = map[KEY_TYPES]?.let { decodeTypes(it) } ?: TransactionType.DEFAULTS,
            categories = map[KEY_CATEGORIES]?.let { decodeCategories(it) } ?: DEFAULT_CATEGORIES,
            appLockEnabled = map[KEY_APP_LOCK]?.toBooleanStrictOrNull() ?: false
        )
    }

    suspend fun saveProfile(p: Profile) {
        put(KEY_NAME, p.name)
        put(KEY_GENDER, p.gender)
    }

    suspend fun saveCurrency(symbol: String) = put(KEY_CURRENCY, symbol)

    suspend fun saveForecastPeriod(key: String) = put(KEY_FORECAST_PERIOD, key)

    suspend fun saveTypes(types: List<TransactionType>) = put(KEY_TYPES, encodeTypes(types))

    suspend fun saveCategories(categories: List<Category>) =
        put(KEY_CATEGORIES, encodeCategories(categories))

    suspend fun markOnboarded() = put(KEY_ONBOARDED, "true")

    suspend fun saveAppLock(enabled: Boolean) = put(KEY_APP_LOCK, enabled.toString())

    private suspend fun put(key: String, value: String) = dao.put(KeyValue(key, value))

    private fun encodeTypes(types: List<TransactionType>): String {
        val arr = JSONArray()
        types.forEach { t ->
            arr.put(
                JSONObject()
                    .put("id", t.id)
                    .put("name", t.name)
                    .put("direction", t.direction.name)
                    .put("color", t.colorArgb)
                    .put("networth", t.countsInNetWorth)
            )
        }
        return arr.toString()
    }

    private fun decodeTypes(json: String): List<TransactionType> {
        val arr = JSONArray(json)
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val id = o.getString("id")
            // Default types take their flag from the code, so older saved data still works
            val default = TransactionType.DEFAULTS.firstOrNull { it.id == id }
            TransactionType(
                id = id,
                name = o.getString("name"),
                direction = Direction.valueOf(o.getString("direction")),
                colorArgb = o.getLong("color"),
                countsInNetWorth = default?.countsInNetWorth ?: o.optBoolean("networth", false)
            )
        }
    }

    private fun encodeCategories(categories: List<Category>): String {
        val arr = JSONArray()
        categories.forEach { c ->
            arr.put(JSONObject().put("name", c.name).put("typeId", c.typeId))
        }
        return arr.toString()
    }

    private fun decodeCategories(json: String): List<Category> {
        val arr = JSONArray(json)
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            Category(name = o.getString("name"), typeId = o.getString("typeId"))
        }
    }

    private companion object {
        const val KEY_NAME = "profile_name"
        const val KEY_GENDER = "profile_gender"
        const val KEY_CURRENCY = "currency"
        const val KEY_FORECAST_DAYS = "forecast_days"
        const val KEY_FORECAST_PERIOD = "forecast_period"
        const val KEY_TYPES = "transaction_types"
        const val KEY_CATEGORIES = "categories"
        const val KEY_ONBOARDED = "onboarded"
        const val KEY_APP_LOCK = "app_lock_enabled"
    }
}