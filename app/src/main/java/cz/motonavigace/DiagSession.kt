package cz.motonavigace

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import cz.motonavigace.CaponordEcu.Pid
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.UUID

/** Stav spojení s jednotkou pro obrazovku Diagnostika. */
sealed interface DiagState {
    data object Connecting : DiagState
    data class Live(val values: Map<Pid, Double>) : DiagState
    data class Failed(val message: String, val locked: Boolean) : DiagState
}

/**
 * Spojení s adaptérem ELM327 přes Bluetooth (SPP) a stálé čtení hodnot z jednotky Caponordu.
 * Rychlé hodnoty (otáčky, plyn) se čtou v každém kole, pomalé (teploty, spínače) jen občas.
 * Při chybě se znovu připojí; když jednotka odmítne klíč, počká déle, aby se nezablokovala.
 */
class DiagSession(private val device: BluetoothDevice) {

    private val _state = MutableStateFlow<DiagState>(DiagState.Connecting)
    val state: StateFlow<DiagState> = _state

    private val _probes = MutableStateFlow<List<CaponordEcu.ProbeResult>?>(null)
    /** Výsledky posledního pokusného čtení chyb, null = ještě neproběhlo. */
    val probes: StateFlow<List<CaponordEcu.ProbeResult>?> = _probes

    @Volatile private var socket: BluetoothSocket? = null
    @Volatile private var probeRequested = false

    /** Pokusné čtení chyb proběhne po dokončení rozběhnutého kola čtení hodnot. */
    fun requestProbe() {
        probeRequested = true
    }

    /** Běží, dokud se nezruší korutina; [close] přeruší čekání na adaptér. */
    suspend fun run() = withContext(Dispatchers.IO) {
        while (currentCoroutineContext().isActive) {
            try {
                _state.value = DiagState.Connecting
                val s = open().also { socket = it }
                val ecu = CaponordEcu(Elm327(s.inputStream, s.outputStream))
                ecu.connect()
                val values = linkedMapOf<Pid, Double>()
                var round = 0
                while (currentCoroutineContext().isActive) {
                    for (pid in Pid.entries) {
                        if (pid.fast || round % SLOW_EVERY == 0) values[pid] = ecu.read(pid)
                    }
                    _state.value = DiagState.Live(values.toMap())
                    round++
                    if (probeRequested) {
                        probeRequested = false
                        _probes.value = CaponordEcu.DtcProbe.entries.map { ecu.probe(it) }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!currentCoroutineContext().isActive) break
                val locked = e is EcuLockedException
                _state.value = DiagState.Failed(e.message ?: e.javaClass.simpleName, locked)
                close()
                delay(if (locked) LOCKED_RETRY_MS else RETRY_MS)
            } finally {
                close()
            }
        }
    }

    fun close() {
        try { socket?.close() } catch (_: IOException) {}
        socket = null
    }

    /** Oprávnění BLUETOOTH_CONNECT kontroluje DiagActivity před spuštěním relace. */
    @SuppressLint("MissingPermission")
    private fun open(): BluetoothSocket {
        val s = device.createInsecureRfcommSocketToServiceRecord(SPP)
        return try {
            s.connect(); s
        } catch (e: IOException) {
            try { s.close() } catch (_: IOException) {}
            // Část levných klonů ELM327 neohlásí službu SPP – zkusí se rovnou kanál 1
            val fallback = try {
                device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
                    .invoke(device, 1) as BluetoothSocket
            } catch (_: Exception) {
                throw e
            }
            fallback.connect()
            fallback
        }
    }

    companion object {
        private val SPP: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        private const val SLOW_EVERY = 10
        private const val RETRY_MS = 5_000L
        private const val LOCKED_RETRY_MS = 15_000L
    }
}
