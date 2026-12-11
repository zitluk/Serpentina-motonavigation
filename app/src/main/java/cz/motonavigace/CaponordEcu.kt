package cz.motonavigace

/** Jednotka odmítla klíč – další pokus až po delší pauze, jinak by se mohla zablokovat. */
class EcuLockedException(message: String) : ElmException(message)

/** Jednotka odmítla čtení, protože není odemčená (vypršela relace) – stačí se připojit znovu. */
class EcuSecurityDeniedException(message: String) : ElmException(message)

/**
 * Čtení živých dat z řídicí jednotky Sagem MC1000 motocyklu Aprilia ETV1000 Caponord
 * přes adaptér ELM327 (ISO 9141-2, K-line, redukce Aprilia 6pin na OBD2).
 *
 * Jen čtení: [request] pustí do jednotky pouze čtení dat (0x22), čtecí dotazy na chyby
 * (pokusné, viz [DtcProbe]) a odemčení (0x27), které jednotka vyžaduje i pro čtení a nic
 * do ní nezapisuje. Mazání chyb, testy ani zápis map aplikace neumí a neposílá.
 *
 * Protokol podle veřejného popisu na moto-abruzzo.net (K. Bianchini): stejné příkazy posílá
 * TuneECU. Rámce odemčení nejsou ověřené na motorce.
 */
class CaponordEcu(private val elm: ElmLink) {

    /** Hodnota z jednotky: identifikátor pro službu 0x22 a přepočet ze 16bitové odpovědi. */
    enum class Pid(val id: Int, val fast: Boolean, val decode: (Int) -> Double) {
        RPM(0x003B, true, { it / 4.0 }),
        THROTTLE(0x0017, true, { lo(it) * 100.0 / 255 * 1.2944 }),
        LOAD(0x001A, true, { lo(it) * 100.0 / 255 }),
        ADVANCE(0x0008, true, { lo(it) / 2.0 - 64 }),
        COOLANT(0x0003, false, { lo(it) - 40.0 }),
        AIR(0x0004, false, { lo(it) - 40.0 }),
        BATTERY(0x0015, false, { lo(it) / 10.0 }),
        O2(0x0028, false, { lo(it) / 200.0 }),
        NEUTRAL(0x000F, false, { if (lo(it) != 0) 1.0 else 0.0 }),
        SIDE_STAND(0x000A, false, { if (lo(it) != 0) 1.0 else 0.0 }),
        FAN(0x0009, false, { if (lo(it) != 0) 1.0 else 0.0 }),
    }

    /**
     * Pokusný dotaz na chybové kódy. Příkaz, kterým je čte TuneECU, není známý, proto se zkouší
     * několik standardních čtecích dotazů a ukáže se, co na který jednotka odpoví.
     * [pairs] = kódy po 2 bajtech za odpovědí (OBD 03/07, KWP 13), jinak po 3 bajtech
     * s bajtem stavu a počtem kódů na začátku (KWP 18).
     */
    enum class DtcProbe(val request: ByteArray, val pairs: Boolean) {
        OBD_STORED(byteArrayOf(0x03), true),
        OBD_PENDING(byteArrayOf(0x07), true),
        OBD_FREEZE_FRAME(byteArrayOf(0x02, 0x02, 0x00), true),
        KWP_READ_DTC(byteArrayOf(0x13), true),
        KWP_BY_STATUS_ALL(byteArrayOf(0x18, 0x00, 0xFF.toByte(), 0x00), false),
        KWP_BY_STATUS_STORED(byteArrayOf(0x18, 0x02, 0xFF.toByte(), 0x00), false),
        KWP_STATUS_OF_DTC(byteArrayOf(0x17, 0xFF.toByte(), 0x00), false),
    }

    /** Výsledek pokusného dotazu: odeslaný příkaz, syrová odpověď jednotky a kódy, pokud se z ní dají vyčíst. */
    data class ProbeResult(val probe: DtcProbe, val request: String, val reply: String, val codes: List<String>)

    /** Pošle pokusný dotaz; chyba spojení nebo „nepodporováno“ se vrátí jako text odpovědi, nevyhazuje se. */
    fun probe(p: DtcProbe): ProbeResult {
        val req = hex(p.request)
        val frames = try {
            requestAll(p.request)
        } catch (e: ElmException) {
            return ProbeResult(p, req, e.message.orEmpty(), emptyList())
        }
        val codes = frames.filter { it[0] != NEGATIVE }.flatMap { decodeDtcs(p, it) }.distinct()
        return ProbeResult(p, req, frames.joinToString("  ") { hex(it) }, codes)
    }

    /** Nastaví adaptér na ISO 9141-2 s hlavičkou jednotky a odemkne čtení. */
    fun connect() {
        elm.command("ATWS")
        for (cmd in SETUP) {
            if (elm.command(cmd).none { it.contains("OK") }) throw ElmException("Adaptér odmítl $cmd")
        }
        unlock()
    }

    /** Přečte jednu hodnotu; odpověď má vždy dva datové bajty, jednobajtové hodnoty jsou v nižším. */
    fun read(pid: Pid): Double {
        val r = request(byteArrayOf(0x22, (pid.id shr 8).toByte(), pid.id.toByte()))
        if (r[0] == NEGATIVE) {
            if (u(r.last()) == NRC_SECURITY_DENIED) throw EcuSecurityDeniedException("Jednotka není odemčená")
            throw ElmException("Jednotka odmítla ${pid.name} (${hex(r)})")
        }
        if (u(r[0]) != 0x62 || r.size < 5 || (u(r[1]) shl 8 or u(r[2])) != pid.id) {
            throw ElmException("Neočekávaná odpověď na ${pid.name}: ${hex(r)}")
        }
        return pid.decode(u(r[3]) shl 8 or u(r[4]))
    }

    /** Odemčení služby 0x27: jednotka pošle seed, aplikace vrátí klíč. Klíč zkouší jen jednou. */
    private fun unlock() {
        val seedReply = request(SEED_REQUEST)
        if (seedReply[0] == NEGATIVE) throw EcuLockedException("Jednotka odmítla odemčení (${hex(seedReply)})")
        if (u(seedReply[0]) != 0x67 || seedReply.size < SEED_REQUEST.size + 2) {
            throw ElmException("Neočekávaná odpověď na odemčení: ${hex(seedReply)}")
        }
        val seed = u(seedReply[SEED_REQUEST.size]) shl 8 or u(seedReply[SEED_REQUEST.size + 1])
        // Nulový seed = jednotka už je odemčená
        if (seed == 0) return
        val k = key(seed)
        val keyReply = request(KEY_SEND + byteArrayOf((k shr 8).toByte(), k.toByte()))
        if (u(keyReply[0]) != 0x67) throw EcuLockedException("Jednotka odmítla klíč (${hex(keyReply)})")
    }

    /**
     * Pošle zprávu jednotce a vrátí její obsah bez hlavičky (3 bajty) a kontrolního součtu.
     * Jiné služby než čtení a odemčení neprojdou – aplikace do jednotky nic nezapisuje.
     */
    internal fun request(message: ByteArray): ByteArray = requestAll(message).first()

    /** Jako [request], ale vrátí všechny rámce – chybové kódy můžou přijít ve více řádcích. */
    internal fun requestAll(message: ByteArray): List<ByteArray> {
        val service = u(message[0])
        require(service in ALLOWED_SERVICES) { "Služba 0x%02X není povolená – jen čtení".format(service) }
        if (service == 0x27) require(message.startsWith(SEED_REQUEST)) { "Jen odemčení pro čtení" }
        val lines = elm.command(hex(message))
        val frames = lines.mapNotNull { parseFrame(it) }
        if (frames.isEmpty()) throw ElmException("Žádná platná odpověď na ${hex(message)}: ${lines.joinToString(" ")}")
        return frames
    }

    companion object {
        private val SETUP = listOf("ATE0", "ATL0", "ATAL", "ATS0", "ATH1", "ATTP3", "ATSH686AF1")
        // Jen čtení: data (22), odemčení (27), čtení chyb a zmrazených hodnot (02, 03, 07, 13, 17, 18).
        // Mazání chyb (04, 14) a vše, co zapisuje nebo ovládá, sem nepatří.
        private val ALLOWED_SERVICES = setOf(0x22, 0x27, 0x02, 0x03, 0x07, 0x13, 0x17, 0x18)
        private const val NEGATIVE: Byte = 0x7F
        private const val NRC_SECURITY_DENIED = 0x33

        // Rámce odemčení tak, jak je zapsal autor popisu – žádost o seed i odeslání klíče
        // začínají stejně. Na motorce zatím neověřené; potvrdí je záznam komunikace TuneECU.
        private val SEED_REQUEST = byteArrayOf(0x27, 0x03, 0x02)
        private val KEY_SEND = SEED_REQUEST

        /** Klíč ke 2bajtovému seedu; ověřeno na obou dvojicích z popisu (8482→3792, 657B→CBD3). */
        fun key(seed: Int): Int = (seed * 0x6789) and 0xFFFF

        /**
         * Řádek od adaptéru s hlavičkami (ATH1): 48 6B D1, obsah, kontrolní součet (součet
         * předchozích bajtů). Vrací obsah, nebo null, když řádek není platná odpověď jednotky.
         */
        fun parseFrame(line: String): ByteArray? {
            val clean = line.replace(" ", "")
            if (clean.length < 10 || clean.length % 2 != 0 || !clean.all { it in "0123456789ABCDEFabcdef" }) return null
            val bytes = ByteArray(clean.length / 2) { clean.substring(2 * it, 2 * it + 2).toInt(16).toByte() }
            if (u(bytes[0]) != 0x48 || u(bytes[1]) != 0x6B) return null
            val sum = bytes.dropLast(1).sumOf { u(it) } and 0xFF
            if (sum != u(bytes.last())) return null
            return bytes.copyOfRange(3, bytes.size - 1)
        }

        /** Kódy z odpovědi na pokusný dotaz; nulové (prázdné místo) vynechá. */
        fun decodeDtcs(p: DtcProbe, frame: ByteArray): List<String> {
            // Za bajtem odpovědi: u 02 02 00 ještě echo PID a čísla snímku, u 18 počet kódů
            val start = when (p) {
                DtcProbe.OBD_FREEZE_FRAME -> 3
                DtcProbe.KWP_BY_STATUS_ALL, DtcProbe.KWP_BY_STATUS_STORED -> 2
                else -> 1
            }
            val step = if (p.pairs) 2 else 3
            return (start until frame.size - 1 step step)
                .map { u(frame[it]) shl 8 or u(frame[it + 1]) }
                .filter { it != 0 }
                .map { dtc(it) }
        }

        /** Dva bajty kódu na zápis typu P0230: horní 2 bity písmeno, zbytek čtyři číslice. */
        fun dtc(code: Int): String =
            "PCBU"[code shr 14 and 3] + "%04X".format(code and 0x3FFF)

        private fun lo(v: Int) = v and 0xFF
        private fun u(b: Byte) = b.toInt() and 0xFF
        private fun hex(b: ByteArray) = b.joinToString("") { "%02X".format(u(it)) }
        private fun ByteArray.startsWith(p: ByteArray) = size >= p.size && p.indices.all { this[it] == p[it] }
    }
}
