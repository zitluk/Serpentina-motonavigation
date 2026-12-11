package cz.motonavigace

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/** Chyba spojení s adaptérem ELM327 nebo s řídicí jednotkou za ním. */
open class ElmException(message: String) : IOException(message)

/** Textové spojení s adaptérem: pošle příkaz a vrátí řádky odpovědi (bez výzvy „>“). */
fun interface ElmLink {
    fun command(cmd: String): List<String>
}

/**
 * Adaptér ELM327 nad libovolným proudem bajtů (Bluetooth socket, v testech pole bajtů).
 * Čte až po výzvu „>“; hlášení adaptéru o chybě sběrnice vyhodí jako [ElmException].
 */
class Elm327(
    private val input: InputStream,
    private val output: OutputStream,
    private val timeoutMs: Long = TIMEOUT_MS,
) : ElmLink {

    override fun command(cmd: String): List<String> {
        output.write("$cmd\r".toByteArray(Charsets.US_ASCII))
        output.flush()
        val lines = readUntilPrompt().split('\r', '\n').map { it.trim() }
            // Adaptér se zapnutým echem vrací i odeslaný příkaz
            .filter { it.isNotEmpty() && it != cmd }
        lines.firstOrNull { line -> line == "?" || ERRORS.any { line.contains(it) } }?.let {
            throw ElmException("$cmd: $it")
        }
        return lines
    }

    private fun readUntilPrompt(): String {
        val text = StringBuilder()
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (input.available() > 0) {
                val c = input.read()
                if (c < 0) throw ElmException("Adaptér ukončil spojení")
                if (c == '>'.code) return text.toString()
                text.append(c.toChar())
            } else {
                Thread.sleep(POLL_MS)
            }
        }
        throw ElmException("Adaptér neodpověděl")
    }

    companion object {
        /** Odpověď jednotky přes ISO 9141 i s pomalou inicializací sběrnice trvá do ~3 s. */
        const val TIMEOUT_MS = 5000L
        private const val POLL_MS = 5L
        private val ERRORS = listOf(
            "NO DATA", "BUS ERROR", "BUS INIT: ...ERROR", "BUS INIT: ERROR", "UNABLE TO CONNECT",
            "STOPPED", "CAN ERROR", "DATA ERROR", "BUFFER FULL", "FB ERROR",
        )
    }
}
