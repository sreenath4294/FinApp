package com.project.finapp.data

import com.project.finapp.config.DEFAULT_CATEGORIES
import com.project.finapp.config.DEFAULT_CURRENCY
import com.project.finapp.config.DEFAULT_FORECAST_PERIOD
import com.project.finapp.config.HomeSection
import com.project.finapp.config.ThemeMode
import com.project.finapp.data.local.KeyValue
import com.project.finapp.data.local.KeyValueDao
import com.project.finapp.data.model.AccountKind
import com.project.finapp.data.model.Asset
import com.project.finapp.data.model.AssetKind
import com.project.finapp.data.model.BankAccount
import com.project.finapp.data.model.Category
import com.project.finapp.data.model.CreditCard
import com.project.finapp.data.model.Direction
import com.project.finapp.data.model.Loan
import com.project.finapp.data.model.LoanAdvance
import com.project.finapp.data.model.Profile
import com.project.finapp.data.model.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth

data class AppState(
    val loaded: Boolean = false,
    val onboarded: Boolean = false,
    val profile: Profile = Profile(),
    val currency: String = DEFAULT_CURRENCY,
    val forecastPeriodKey: String = DEFAULT_FORECAST_PERIOD,
    val types: List<TransactionType> = TransactionType.DEFAULTS,
    val categories: List<Category> = DEFAULT_CATEGORIES,
    val appLockEnabled: Boolean = false,
    val loans: List<Loan> = emptyList(),
    val cards: List<CreditCard> = emptyList(),
    val accounts: List<BankAccount> = emptyList(),
    val assets: List<Asset> = emptyList(),
    val includeLiabilities: Boolean = true,
    val homeSections: Set<HomeSection> = HomeSection.entries.toSet(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM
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
            forecastPeriodKey = map[KEY_FORECAST_PERIOD]
                ?: map[KEY_FORECAST_DAYS]
                ?: DEFAULT_FORECAST_PERIOD,
            types = map[KEY_TYPES]?.let { withMissingDefaults(decodeTypes(it)) }
                ?: TransactionType.DEFAULTS,
            categories = map[KEY_CATEGORIES]?.let { decodeCategories(it) } ?: DEFAULT_CATEGORIES,
            appLockEnabled = map[KEY_APP_LOCK]?.toBooleanStrictOrNull() ?: false,
            loans = map[KEY_LOANS]?.let { decodeLoans(it) } ?: emptyList(),
            cards = map[KEY_CARDS]?.let { decodeCards(it) } ?: emptyList(),
            accounts = map[KEY_ACCOUNTS]?.let { decodeAccounts(it) } ?: emptyList(),
            assets = map[KEY_ASSETS]?.let { decodeAssets(it) } ?: emptyList(),
            includeLiabilities = map[KEY_INCLUDE_LIAB]?.toBooleanStrictOrNull() ?: true,
            homeSections = HomeSection.entries.filter { section ->
                map[SECTION_PREFIX + section.key]?.toBooleanStrictOrNull() ?: true
            }.toSet(),
            themeMode = ThemeMode.entries.firstOrNull { it.key == map[KEY_THEME] } ?: ThemeMode.SYSTEM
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

    suspend fun saveLoans(loans: List<Loan>) = put(KEY_LOANS, encodeLoans(loans))

    suspend fun saveCards(cards: List<CreditCard>) = put(KEY_CARDS, encodeCards(cards))

    suspend fun saveAccounts(accounts: List<BankAccount>) =
        put(KEY_ACCOUNTS, encodeAccounts(accounts))

    suspend fun saveAssets(assets: List<Asset>) = put(KEY_ASSETS, encodeAssets(assets))

    suspend fun saveIncludeLiabilities(include: Boolean) =
        put(KEY_INCLUDE_LIAB, include.toString())

    suspend fun saveHomeSection(section: HomeSection, shown: Boolean) =
        put(SECTION_PREFIX + section.key, shown.toString())

    suspend fun saveThemeMode(mode: ThemeMode) = put(KEY_THEME, mode.key)

    private suspend fun put(key: String, value: String) = dao.put(KeyValue(key, value))

    // Adds any default types missing from saved data, such as Card payment or Asset
    private fun withMissingDefaults(saved: List<TransactionType>): List<TransactionType> =
        saved + TransactionType.DEFAULTS.filter { d -> saved.none { it.id == d.id } }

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

    private fun encodeCards(cards: List<CreditCard>): String {
        val arr = JSONArray()
        cards.forEach { c ->
            arr.put(
                JSONObject()
                    .put("id", c.id)
                    .put("name", c.name)
                    .put("bank", c.bank)
                    .put("last4", c.last4)
                    .put("limit", c.creditLimit)
                    .put("statement", c.statementDay)
                    .put("due", c.dueDay)
                    .put("outstanding", c.outstandingAmount)
                    .put("asOf", c.outstandingAsOfEpochDay)
            )
        }
        return arr.toString()
    }

    private fun decodeCards(json: String): List<CreditCard> {
        val arr = JSONArray(json)
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            CreditCard(
                id = o.getString("id"),
                name = o.getString("name"),
                bank = o.optString("bank", ""),
                last4 = o.optString("last4", ""),
                creditLimit = o.getDouble("limit"),
                statementDay = o.getInt("statement"),
                dueDay = o.getInt("due"),
                outstandingAmount = o.optDouble("outstanding", 0.0),
                outstandingAsOfEpochDay = o.getLong("asOf")
            )
        }
    }

    private fun encodeAccounts(accounts: List<BankAccount>): String {
        val arr = JSONArray()
        accounts.forEach { a ->
            arr.put(
                JSONObject()
                    .put("id", a.id)
                    .put("name", a.name)
                    .put("kind", a.kind.key)
                    .put("opening", a.openingBalance)
                    .put("asOf", a.openingAsOfEpochDay)
            )
        }
        return arr.toString()
    }

    private fun decodeAccounts(json: String): List<BankAccount> {
        val arr = JSONArray(json)
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            BankAccount(
                id = o.getString("id"),
                name = o.getString("name"),
                kind = AccountKind.fromKey(o.optString("kind", "bank")),
                openingBalance = o.getDouble("opening"),
                openingAsOfEpochDay = o.getLong("asOf")
            )
        }
    }

    private fun encodeAssets(assets: List<Asset>): String {
        val arr = JSONArray()
        assets.forEach { a ->
            arr.put(
                JSONObject()
                    .put("id", a.id)
                    .put("name", a.name)
                    .put("kind", a.kind.key)
                    .put("value", a.estimatedValue)
                    .put("asOf", a.valuedOnEpochDay)
            )
        }
        return arr.toString()
    }

    private fun decodeAssets(json: String): List<Asset> {
        val arr = JSONArray(json)
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            Asset(
                id = o.getString("id"),
                name = o.getString("name"),
                kind = AssetKind.fromKey(o.optString("kind", "other")),
                estimatedValue = o.getDouble("value"),
                valuedOnEpochDay = o.getLong("asOf")
            )
        }
    }

    private fun encodeLoans(loans: List<Loan>): String {
        val arr = JSONArray()
        loans.forEach { l ->
            val missed = JSONArray()
            l.missedMonths.forEach { missed.put(it) }
            val adv = JSONArray()
            l.advances.forEach { a ->
                adv.put(
                    JSONObject()
                        .put("month", a.month)
                        .put("amount", a.amount)
                        .put("txId", a.txId ?: JSONObject.NULL)
                        .put("epochDay", a.epochDay ?: JSONObject.NULL)
                )
            }
            val paidTx = JSONArray()
            l.paidTxIds.forEach { paidTx.put(it) }
            arr.put(
                JSONObject()
                    .put("id", l.id)
                    .put("name", l.name)
                    .put("principal", l.principal)
                    .put("rate", l.annualRatePercent)
                    .put("emi", l.emiAmount)
                    .put("tenure", l.tenureMonths)
                    .put("sanction", l.sanctionMonth ?: "")
                    .put("start", l.repaymentStartMonth)
                    .put("emiDay", l.emiDay)
                    .put("paid", l.paidCount)
                    .put("missed", missed)
                    .put("advances", adv)
                    .put("countPast", l.countPastEmisInBalance)
                    .put("series", l.seriesTxId ?: JSONObject.NULL)
                    .put("paidTx", paidTx)
                    .put("accountId", l.accountId ?: JSONObject.NULL)
                    .put("cardId", l.cardId ?: JSONObject.NULL)
            )
        }
        return arr.toString()
    }

    private fun decodeLoans(json: String): List<Loan> {
        val arr = JSONArray(json)
        return List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val start = o.optString("start", "").ifBlank {
                YearMonth.from(LocalDate.ofEpochDay(o.getLong("firstEpochDay"))).toString()
            }
            val missedArr = o.optJSONArray("missed")
            val advArr = o.optJSONArray("advances")
            val paidArr = o.optJSONArray("paidTx")
            Loan(
                id = o.getString("id"),
                name = o.getString("name"),
                principal = o.getDouble("principal"),
                annualRatePercent = o.getDouble("rate"),
                emiAmount = o.getDouble("emi"),
                tenureMonths = o.getInt("tenure"),
                sanctionMonth = o.optString("sanction", "").ifBlank { null },
                repaymentStartMonth = start,
                emiDay = o.optInt("emiDay", 1),
                paidCount = o.optInt("paid", 0),
                missedMonths = missedArr?.let { a -> List(a.length()) { idx -> a.getString(idx) } }
                    ?: emptyList(),
                advances = advArr?.let { a ->
                    List(a.length()) { idx ->
                        val x = a.getJSONObject(idx)
                        LoanAdvance(
                            month = x.getString("month"),
                            amount = x.getDouble("amount"),
                            txId = if (x.isNull("txId")) null else x.getLong("txId"),
                            epochDay = if (x.isNull("epochDay")) null else x.getLong("epochDay")
                        )
                    }
                } ?: emptyList(),
                countPastEmisInBalance = o.optBoolean("countPast", false),
                seriesTxId = if (o.isNull("series")) null else o.getLong("series"),
                paidTxIds = paidArr?.let { a -> List(a.length()) { idx -> a.getLong(idx) } }
                    ?: emptyList(),
                accountId = if (o.isNull("accountId")) null else o.getString("accountId"),
                cardId = if (o.isNull("cardId")) null else o.getString("cardId")
            )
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
        const val KEY_LOANS = "loans"
        const val KEY_CARDS = "credit_cards"
        const val KEY_ACCOUNTS = "bank_accounts"
        const val KEY_ASSETS = "assets"
        const val KEY_INCLUDE_LIAB = "networth_include_liabilities"
        const val KEY_THEME = "theme_mode"
        const val SECTION_PREFIX = "home_section_"
    }
}