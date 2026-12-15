package cz.motonavigace

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Údaje o motorce a servisní připomínky (object [Maintenance]). Uloženo jen v zařízení – VIN
 * a SPZ nejdou nikam ven, ani do zpětné vazby, ani při sdílení.
 *
 * Vestavěné položky se ukládají jen jako [Maintenance.Item.key] (popisek je ve strings.xml,
 * ať zůstane ve zvoleném jazyce); vlastní položky mají [Maintenance.Item.customLabel].
 */
object BikeInfo {
    private lateinit var prefs: SharedPreferences

    fun init(context: Context) {
        prefs = context.applicationContext.getSharedPreferences("bike", Context.MODE_PRIVATE)
    }

    // ---------------------------------------------------------------- info o motorce

    var model: String
        get() = prefs.getString("model", "").orEmpty()
        set(value) = prefs.edit { putString("model", value) }

    var vin: String
        get() = prefs.getString("vin", "").orEmpty()
        set(value) = prefs.edit { putString("vin", value) }

    var plate: String
        get() = prefs.getString("plate", "").orEmpty()
        set(value) = prefs.edit { putString("plate", value) }

    var note: String
        get() = prefs.getString("note", "").orEmpty()
        set(value) = prefs.edit { putString("note", value) }

    var year: Int?
        get() = intOrNull("year")
        set(value) = putIntOrNull("year", value)

    var inServiceSince: LocalDate?
        get() = dateOrNull("in_service_since")
        set(value) = putDateOrNull("in_service_since", value)

    var inspectionValid: LocalDate?
        get() = dateOrNull("inspection_valid")
        set(value) = putDateOrNull("inspection_valid", value)

    var insuranceValid: LocalDate?
        get() = dateOrNull("insurance_valid")
        set(value) = putDateOrNull("insurance_valid", value)

    val hasAnyInfo: Boolean
        get() = model.isNotEmpty() || vin.isNotEmpty() || plate.isNotEmpty() || note.isNotEmpty() ||
            year != null || inServiceSince != null || inspectionValid != null || insuranceValid != null

    // ---------------------------------------------------------------- odhad tachometru

    /** Základ pro odhad: stav tachometru k datu – uživatel ho zadá, další jízdy se přičítají samy. */
    var odometerBaseKm: Int?
        get() = intOrNull("odo_base_km")
        set(value) = putIntOrNull("odo_base_km", value)

    var odometerBaseDate: LocalDate?
        get() = dateOrNull("odo_base_date")
        set(value) = putDateOrNull("odo_base_date", value)

    /** Ruční přepsání: nastaví základ na [km] k dnešku – žádný jiný stav není potřeba. */
    fun setOdometer(km: Int, today: LocalDate) {
        odometerBaseKm = km
        odometerBaseDate = today
    }

    /** Odhad podle základu a zaznamenaných jízd (ne importovaných tras) po datu základu. */
    fun estimateOdometer(rides: List<Pair<LocalDate, Double>>): Int? {
        val base = odometerBaseKm ?: return null
        val date = odometerBaseDate ?: return null
        return Maintenance.estimateOdometer(base, date, rides)
    }

    // ---------------------------------------------------------------- servisní položky

    /** Vestavěné položky s výchozím intervalem; doplní se při prvním načtení, hned se neukládají. */
    val BUILTIN = listOf(
        Maintenance.Item(key = "oil", intervalKm = 6000, intervalMonths = 12),
        Maintenance.Item(key = "air_filter", intervalKm = 12000),
        Maintenance.Item(key = "spark_plugs", intervalKm = 10000),
        Maintenance.Item(key = "coolant", intervalMonths = 24),
        Maintenance.Item(key = "brake_fluid", intervalMonths = 24),
        Maintenance.Item(key = "valve_clearance", intervalKm = 12000),
        // Řemen/řetěz rozvodů se mezi motorkami hodně liší (u řemenů bývá kratší) – jedna
        // orientační výchozí hodnota, popisek na to upozorňuje
        Maintenance.Item(key = "timing", intervalKm = 24000, intervalMonths = 48),
        Maintenance.Item(key = "chain", intervalKm = 1000),
        Maintenance.Item(key = "brake_pads", intervalKm = 10000),
        Maintenance.Item(key = "fork_oil", intervalKm = 20000, intervalMonths = 24),
        Maintenance.Item(key = "battery", intervalMonths = 12),
    )

    /** Pořadí vestavěných klíčů v [BUILTIN]; vlastní položky (key == null) jdou vždy za ně. */
    private val builtinOrder = BUILTIN.mapIndexedNotNull { i, item -> item.key?.let { it to i } }.toMap()

    fun loadItems(): List<Maintenance.Item> {
        val saved = loadSavedItems()
        val savedKeys = saved.mapNotNull { it.key }.toSet()
        val merged = saved + BUILTIN.filter { it.key !in savedKeys }
        return merged.sortedBy { builtinOrder[it.key] ?: Int.MAX_VALUE }
    }

    fun saveItems(items: List<Maintenance.Item>) {
        val array = JSONArray()
        items.forEach { item ->
            val o = JSONObject()
            o.put("key", item.key)
            o.put("label", item.customLabel)
            item.intervalKm?.let { o.put("interval_km", it) }
            item.intervalMonths?.let { o.put("interval_months", it) }
            item.lastKm?.let { o.put("last_km", it) }
            item.lastDate?.let { o.put("last_date", it.toEpochDay()) }
            array.put(o)
        }
        prefs.edit { putString("items", array.toString()) }
    }

    private fun loadSavedItems(): List<Maintenance.Item> {
        val json = prefs.getString("items", null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(json)
            List(array.length()) { i ->
                val o = array.getJSONObject(i)
                Maintenance.Item(
                    key = o.optString("key").ifEmpty { null },
                    customLabel = o.optString("label"),
                    intervalKm = o.optInt("interval_km", -1).takeIf { it >= 0 },
                    intervalMonths = o.optInt("interval_months", -1).takeIf { it >= 0 },
                    lastKm = o.optInt("last_km", -1).takeIf { it >= 0 },
                    lastDate = if (o.has("last_date")) LocalDate.ofEpochDay(o.getLong("last_date")) else null,
                )
            }
        }.getOrDefault(emptyList())
    }

    // ---------------------------------------------------------------- uložení prostých polí

    private fun intOrNull(key: String) = prefs.getInt(key, -1).takeIf { it >= 0 }
    private fun putIntOrNull(key: String, value: Int?) = prefs.edit {
        if (value == null) remove(key) else putInt(key, value)
    }

    private fun dateOrNull(key: String) = prefs.getLong(key, -1).takeIf { it >= 0 }?.let { LocalDate.ofEpochDay(it) }
    private fun putDateOrNull(key: String, value: LocalDate?) = prefs.edit {
        if (value == null) remove(key) else putLong(key, value.toEpochDay())
    }
}
