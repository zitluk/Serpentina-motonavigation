package cz.motonavigace

import android.app.DatePickerDialog
import android.os.Bundle
import android.text.InputType
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import cz.motonavigace.databinding.ActivityBikeBinding
import cz.motonavigace.databinding.ItemStatBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar

/**
 * Info o motorce a servisní připomínky podle najetých km/měsíců (object [Maintenance]).
 * Dostupné pro všechny výrobce, ne jen pro ty s Diagnostikou.
 */
class BikeActivity : AppCompatActivity() {

    private lateinit var b: ActivityBikeBinding
    private var items: List<Maintenance.Item> = emptyList()
    private var odometer: Int? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityBikeBinding.inflate(layoutInflater)
        setContentView(b.root)
        setupEdgeToEdge(b.root)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        b.btnEditInfo.setOnClickListener { editInfo() }
        b.btnEditOdometer.setOnClickListener { editOdometer() }
        b.btnAddItem.setOnClickListener { addItem() }
        refresh()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun refresh() {
        renderInfo()
        items = BikeInfo.loadItems()
        lifecycleScope.launch {
            odometer = withContext(Dispatchers.IO) { estimateOdometer() }
            renderOdometer()
            renderItems()
        }
    }

    // ---------------------------------------------------------------- info o motorce

    private fun renderInfo() {
        b.info.text = if (!BikeInfo.hasAnyInfo) getString(R.string.bike_info_empty) else listOfNotNull(
            BikeInfo.model.takeIf { it.isNotEmpty() },
            BikeInfo.year?.toString(),
            BikeInfo.vin.takeIf { it.isNotEmpty() }?.let { getString(R.string.bike_vin, it) },
            BikeInfo.plate.takeIf { it.isNotEmpty() }?.let { getString(R.string.bike_plate, it) },
            BikeInfo.inServiceSince?.let { getString(R.string.bike_in_service_since, it.toString()) },
            BikeInfo.inspectionValid?.let { getString(R.string.bike_inspection_valid, it.toString()) },
            BikeInfo.insuranceValid?.let { getString(R.string.bike_insurance_valid, it.toString()) },
            BikeInfo.note.takeIf { it.isNotEmpty() },
        ).joinToString("\n")
    }

    private fun editInfo() {
        val model = field(BikeInfo.model, R.string.bike_model_hint)
        val year = field(BikeInfo.year?.toString().orEmpty(), R.string.bike_year_hint, InputType.TYPE_CLASS_NUMBER)
        val vin = field(BikeInfo.vin, R.string.bike_vin_hint)
        val plate = field(BikeInfo.plate, R.string.bike_plate_hint)
        val note = field(BikeInfo.note, R.string.bike_note_hint, InputType.TYPE_TEXT_FLAG_MULTI_LINE, minLines = 3)
        var inService = BikeInfo.inServiceSince
        var inspection = BikeInfo.inspectionValid
        var insurance = BikeInfo.insuranceValid
        val inServiceRow = dateRow(R.string.bike_in_service_since_hint, inService) { inService = it }
        val inspectionRow = dateRow(R.string.bike_inspection_valid_hint, inspection) { inspection = it }
        val insuranceRow = dateRow(R.string.bike_insurance_valid_hint, insurance) { insurance = it }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (24 * resources.displayMetrics.density).toInt()
            setPadding(pad, (8 * resources.displayMetrics.density).toInt(), pad, 0)
            addView(model); addView(year); addView(vin); addView(plate)
            addView(inServiceRow); addView(inspectionRow); addView(insuranceRow)
            addView(note)
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.bike_info_title)
            .setView(content)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                BikeInfo.model = model.editText?.text?.toString()?.trim().orEmpty()
                BikeInfo.year = year.editText?.text?.toString()?.trim()?.toIntOrNull()
                BikeInfo.vin = vin.editText?.text?.toString()?.trim().orEmpty()
                BikeInfo.plate = plate.editText?.text?.toString()?.trim().orEmpty()
                BikeInfo.note = note.editText?.text?.toString()?.trim().orEmpty()
                BikeInfo.inServiceSince = inService
                BikeInfo.inspectionValid = inspection
                BikeInfo.insuranceValid = insurance
                refresh()
            }
            .show()
    }

    // ---------------------------------------------------------------- tachometr

    /** Jen zaznamenané jízdy (ne importované trasy) od data základu – ušetří parsování ostatních GPX. */
    private suspend fun estimateOdometer(): Int? {
        val base = BikeInfo.odometerBaseDate ?: return null
        val baseMillis = base.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val files = Storage.trackFiles().filter { it.name.startsWith("jizda-") && it.lastModified() >= baseMillis }
        val rides = files.mapNotNull { file ->
            runCatching { TrackLibrary.load(file) }.getOrNull()?.let {
                java.time.Instant.ofEpochMilli(it.startTime).atZone(ZoneId.systemDefault()).toLocalDate() to it.stats.distanceMeters
            }
        }
        return BikeInfo.estimateOdometer(rides)
    }

    private fun renderOdometer() {
        b.odometer.text = odometer?.let { getString(R.string.bike_odometer_value, it) } ?: getString(R.string.bike_odometer_unknown)
    }

    private fun editOdometer() {
        val km = field(odometer?.toString().orEmpty(), R.string.bike_odometer_hint, InputType.TYPE_CLASS_NUMBER)
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.bike_odometer_title)
            .setView(km)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                km.editText?.text?.toString()?.trim()?.toIntOrNull()?.let { BikeInfo.setOdometer(it, LocalDate.now()) }
                refresh()
            }
            .show()
    }

    // ---------------------------------------------------------------- servisní položky

    private fun renderItems() {
        b.items.removeAllViews()
        val today = LocalDate.now()
        val km = odometer
        for (item in items) {
            val card = ItemStatBinding.inflate(layoutInflater, b.items, false)
            card.root.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            card.label.text = label(item)
            card.value.apply {
                maxLines = 3
                text = statusText(item, km, today)
                setTextColor(statusColor(item.status(km ?: 0, today)))
            }
            card.root.setOnClickListener { itemMenu(item) }
            b.items.addView(card.root)
        }
    }

    private fun label(item: Maintenance.Item): String = item.key?.let {
        getString(resources.getIdentifier("bike_item_$it", "string", packageName))
    } ?: item.customLabel

    private fun statusText(item: Maintenance.Item, km: Int?, today: LocalDate): String {
        val last = listOfNotNull(
            item.lastKm?.let { getString(R.string.bike_item_last_km, it) },
            item.lastDate?.let { it.toString() },
        ).joinToString(" · ").ifEmpty { getString(R.string.bike_item_never) }
        val remaining = km?.let { item.remainingKm(it) }
        val due = item.dueDate()
        val next = listOfNotNull(
            remaining?.let { getString(R.string.bike_item_remaining_km, it) },
            due?.toString(),
        ).joinToString(" · ")
        return if (next.isEmpty()) last else "$last\n$next"
    }

    private fun statusColor(status: Maintenance.Status) = com.google.android.material.color.MaterialColors.getColor(
        this,
        when (status) {
            Maintenance.Status.OVERDUE -> androidx.appcompat.R.attr.colorError
            Maintenance.Status.SOON -> androidx.appcompat.R.attr.colorPrimary
            Maintenance.Status.OK, Maintenance.Status.UNKNOWN -> android.R.attr.textColorPrimary
        }, 0)

    private fun itemMenu(item: Maintenance.Item) {
        val km = odometer
        GloveMenu.show(this, label(item), listOfNotNull(
            km?.let {
                GloveMenu.Item(getString(R.string.bike_item_service_now, it), highlighted = true) {
                    saveItem(item.copy(lastKm = it, lastDate = LocalDate.now()))
                }
            },
            GloveMenu.Item(getString(R.string.bike_item_edit_last)) { editLastService(item) },
            GloveMenu.Item(getString(R.string.bike_item_edit_interval)) { editInterval(item) },
            if (item.key != null) GloveMenu.Item(getString(R.string.bike_item_reset)) { resetItem(item) }
            else GloveMenu.Item(getString(R.string.delete)) { deleteItem(item) },
        ))
    }

    /** Vrátí vestavěnou položku na výchozí interval a smaže poslední servis – ne u vlastních položek. */
    private fun resetItem(item: Maintenance.Item) {
        BikeInfo.saveItems(items.filterNot { it.key == item.key })
        refresh()
    }

    private fun editLastService(item: Maintenance.Item) {
        val km = field(item.lastKm?.toString().orEmpty(), R.string.bike_item_last_km_hint, InputType.TYPE_CLASS_NUMBER)
        var date = item.lastDate
        val row = dateRow(R.string.bike_item_last_date_hint, date) { date = it }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (24 * resources.displayMetrics.density).toInt()
            setPadding(pad, (8 * resources.displayMetrics.density).toInt(), pad, 0)
            addView(km); addView(row)
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.bike_item_edit_last)
            .setView(content)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                saveItem(item.copy(lastKm = km.editText?.text?.toString()?.trim()?.toIntOrNull(), lastDate = date))
            }
            .show()
    }

    private fun editInterval(item: Maintenance.Item) {
        val km = field(item.intervalKm?.toString().orEmpty(), R.string.bike_item_interval_km_hint, InputType.TYPE_CLASS_NUMBER)
        val months = field(item.intervalMonths?.toString().orEmpty(), R.string.bike_item_interval_months_hint, InputType.TYPE_CLASS_NUMBER)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (24 * resources.displayMetrics.density).toInt()
            setPadding(pad, (8 * resources.displayMetrics.density).toInt(), pad, 0)
            addView(km); addView(months)
        }
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.bike_item_edit_interval)
            .setView(content)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                saveItem(item.copy(
                    intervalKm = km.editText?.text?.toString()?.trim()?.toIntOrNull(),
                    intervalMonths = months.editText?.text?.toString()?.trim()?.toIntOrNull(),
                ))
            }
            .show()
    }

    private fun addItem() {
        val label = field("", R.string.bike_item_label_hint)
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.bike_add_item)
            .setView(label)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val text = label.editText?.text?.toString()?.trim().orEmpty()
                if (text.isNotEmpty()) saveItem(Maintenance.Item(key = null, customLabel = text))
            }
            .show()
    }

    private fun saveItem(item: Maintenance.Item) {
        BikeInfo.saveItems(items.filterNot { matches(it, item) } + item)
        refresh()
    }

    private fun deleteItem(item: Maintenance.Item) {
        BikeInfo.saveItems(items.filterNot { matches(it, item) })
        refresh()
    }

    private fun matches(a: Maintenance.Item, b: Maintenance.Item) =
        if (a.key != null || b.key != null) a.key == b.key else a.customLabel == b.customLabel

    // ---------------------------------------------------------------- pomocné UI

    private fun field(value: String, hint: Int, inputType: Int = InputType.TYPE_CLASS_TEXT, minLines: Int = 1): TextInputLayout {
        val layout = TextInputLayout(this).apply {
            this.hint = getString(hint)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            setPadding(0, (8 * resources.displayMetrics.density).toInt(), 0, 0)
        }
        layout.addView(TextInputEditText(this).apply {
            this.inputType = inputType
            this.minLines = minLines
            setText(value)
        })
        return layout
    }

    /** Tlačítko, které otevře DatePickerDialog; [onChange] se volá při každé volbě data. */
    private fun dateRow(hint: Int, initial: LocalDate?, onChange: (LocalDate?) -> Unit): com.google.android.material.button.MaterialButton {
        val button = com.google.android.material.button.MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle)
        button.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT,
        ).apply { topMargin = (8 * resources.displayMetrics.density).toInt() }
        var current = initial
        fun label() { button.text = current?.toString() ?: getString(hint) }
        label()
        button.setOnClickListener {
            val d = current ?: LocalDate.now()
            val cal = Calendar.getInstance().apply { set(d.year, d.monthValue - 1, d.dayOfMonth) }
            DatePickerDialog(this, { _, y, m, day ->
                current = LocalDate.of(y, m + 1, day)
                onChange(current)
                label()
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
        }
        return button
    }
}
