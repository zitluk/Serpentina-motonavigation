package cz.motonavigace

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.LinearLayout
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import cz.motonavigace.CaponordEcu.Pid
import cz.motonavigace.databinding.ActivityDiagBinding
import cz.motonavigace.databinding.ItemStatBinding
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Diagnostika Aprilia ETV1000 Caponord přes adaptér ELM327: jen čtení živých hodnot
 * z řídicí jednotky (otáčky, teploty, plyn, baterie…), do jednotky se nic nezapisuje.
 */
class DiagActivity : AppCompatActivity() {

    private lateinit var b: ActivityDiagBinding
    private val cards = mutableMapOf<Pid, ItemStatBinding>()
    private var session: DiagSession? = null
    private var job: Job? = null

    private val connectPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) start() else b.status.setText(R.string.diag_no_permission)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityDiagBinding.inflate(layoutInflater)
        setContentView(b.root)
        setupEdgeToEdge(b.root)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        var row: LinearLayout? = null
        Pid.entries.forEachIndexed { i, pid ->
            if (i % 2 == 0) row = LinearLayout(this).also { b.values.addView(it) }
            cards[pid] = ItemStatBinding.inflate(layoutInflater, row, true).apply {
                label.setText(label(pid))
                value.text = "–"
            }
        }
        b.btnAdapter.setOnClickListener { pickAdapter() }
        b.btnProbe.setOnClickListener {
            session?.requestProbe()
            b.btnProbe.isEnabled = false
            b.btnProbe.setText(R.string.diag_dtc_probing)
        }
        // Prázdná pokusná pole – co který dotaz posílá, je vidět ještě před připojením
        renderProbes(null)
    }

    override fun onStart() {
        super.onStart()
        start()
    }

    override fun onStop() {
        super.onStop()
        stop()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    /** Spustí čtení, když je Bluetooth zapnutý, povolený a adaptér vybraný. */
    private fun start() {
        stop()
        val adapter = bluetooth() ?: return
        if (!hasConnectPermission()) {
            connectPermission.launch(Manifest.permission.BLUETOOTH_CONNECT)
            return
        }
        if (!adapter.isEnabled) {
            b.status.setText(R.string.diag_bt_off)
            return
        }
        val address = Settings.diagAdapter
        if (address.isEmpty() || !BluetoothAdapter.checkBluetoothAddress(address)) {
            pickAdapter()
            return
        }
        val device = adapter.getRemoteDevice(address)
        val s = DiagSession(device).also { session = it }
        val name = deviceName(device)
        // Zobrazení i čtení končí spolu se zrušením úlohy v stop()
        job = lifecycleScope.launch {
            launch { s.state.collect { render(it, name) } }
            launch {
                s.probes.collect {
                    if (it == null) return@collect
                    renderProbes(it)
                    b.btnProbe.setText(R.string.diag_dtc_probe)
                    b.btnProbe.isEnabled = s.state.value is DiagState.Live
                }
            }
            s.run()
        }
    }

    private fun stop() {
        job?.cancel()
        job = null
        session?.close()
        session = null
    }

    /** Výběr ze spárovaných zařízení – adaptér se páruje v nastavení Bluetooth (PIN 1234 nebo 0000). */
    private fun pickAdapter() {
        val adapter = bluetooth() ?: return
        if (!hasConnectPermission()) {
            connectPermission.launch(Manifest.permission.BLUETOOTH_CONNECT)
            return
        }
        if (!adapter.isEnabled) {
            b.status.setText(R.string.diag_bt_off)
            return
        }
        val bonded = try { adapter.bondedDevices.orEmpty().toList() } catch (_: SecurityException) { emptyList() }
        if (bonded.isEmpty()) {
            b.status.setText(R.string.diag_no_paired)
            return
        }
        GloveMenu.show(this, getString(R.string.diag_pick_adapter), bonded.map { device ->
            GloveMenu.Item(deviceName(device), checked = device.address == Settings.diagAdapter) {
                Settings.diagAdapter = device.address
                start()
            }
        })
    }

    /** Jedno pole na každý pokusný dotaz: co se poslalo, co jednotka odpověděla a jaké kódy z toho vyšly. */
    private fun renderProbes(results: List<CaponordEcu.ProbeResult>?) {
        b.probes.removeAllViews()
        for (p in CaponordEcu.DtcProbe.entries) {
            val r = results?.firstOrNull { it.probe == p }
            val card = ItemStatBinding.inflate(layoutInflater, b.probes, false)
            card.root.layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            card.label.text = getString(R.string.diag_dtc_request, p.request.joinToString(" ") { "%02X".format(it) }, getString(probeName(p)))
            card.value.apply {
                maxLines = Int.MAX_VALUE
                setTextAppearance(com.google.android.material.R.style.TextAppearance_Material3_BodyMedium)
                typeface = android.graphics.Typeface.MONOSPACE
                text = when {
                    r == null -> "–"
                    r.codes.isNotEmpty() -> getString(R.string.diag_dtc_codes, r.codes.joinToString(", "), r.reply)
                    else -> getString(R.string.diag_dtc_reply, r.reply)
                }
            }
            b.probes.addView(card.root)
        }
    }

    private fun probeName(p: CaponordEcu.DtcProbe) = when (p) {
        CaponordEcu.DtcProbe.OBD_STORED -> R.string.diag_probe_obd_stored
        CaponordEcu.DtcProbe.OBD_PENDING -> R.string.diag_probe_obd_pending
        CaponordEcu.DtcProbe.OBD_FREEZE_FRAME -> R.string.diag_probe_obd_freeze
        CaponordEcu.DtcProbe.KWP_READ_DTC -> R.string.diag_probe_kwp_read
        CaponordEcu.DtcProbe.KWP_BY_STATUS_ALL -> R.string.diag_probe_kwp_all
        CaponordEcu.DtcProbe.KWP_BY_STATUS_STORED -> R.string.diag_probe_kwp_stored
        CaponordEcu.DtcProbe.KWP_STATUS_OF_DTC -> R.string.diag_probe_kwp_status
    }

    private fun render(state: DiagState, name: String) {
        // Pokusné čtení jen při živém spojení; během čtení zůstane tlačítko vypnuté
        if (b.btnProbe.text == getString(R.string.diag_dtc_probe)) b.btnProbe.isEnabled = state is DiagState.Live
        when (state) {
            is DiagState.Connecting -> b.status.text = getString(R.string.diag_connecting, name)
            is DiagState.Failed -> b.status.text = getString(
                if (state.locked) R.string.diag_locked else R.string.diag_failed, state.message)
            is DiagState.Live -> {
                b.status.text = getString(R.string.diag_connected, name)
                for ((pid, v) in state.values) cards[pid]?.value?.text = format(pid, v)
            }
        }
    }

    private fun bluetooth(): BluetoothAdapter? =
        getSystemService(BluetoothManager::class.java)?.adapter.also {
            if (it == null) b.status.setText(R.string.diag_no_bt)
        }

    private fun hasConnectPermission() = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    private fun deviceName(device: BluetoothDevice): String =
        (if (hasConnectPermission()) try { device.name } catch (_: SecurityException) { null } else null)
            ?: device.address

    private fun label(pid: Pid) = when (pid) {
        Pid.RPM -> R.string.diag_rpm
        Pid.THROTTLE -> R.string.diag_throttle
        Pid.LOAD -> R.string.diag_load
        Pid.ADVANCE -> R.string.diag_advance
        Pid.COOLANT -> R.string.diag_coolant
        Pid.AIR -> R.string.diag_air
        Pid.BATTERY -> R.string.diag_battery
        Pid.O2 -> R.string.diag_o2
        Pid.NEUTRAL -> R.string.diag_neutral
        Pid.SIDE_STAND -> R.string.diag_side_stand
        Pid.FAN -> R.string.diag_fan
    }

    private fun format(pid: Pid, v: Double): String = when (pid) {
        Pid.RPM -> "${v.roundToInt()}"
        Pid.THROTTLE, Pid.LOAD -> "${v.roundToInt()} %"
        Pid.ADVANCE -> "%.1f°".format(v)
        Pid.COOLANT, Pid.AIR -> "${v.roundToInt()} °C"
        Pid.BATTERY -> "%.1f V".format(v)
        Pid.O2 -> "%.2f V".format(v)
        Pid.NEUTRAL, Pid.SIDE_STAND, Pid.FAN -> getString(if (v != 0.0) R.string.diag_on else R.string.diag_off)
    }
}
