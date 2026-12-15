package cz.motonavigace

import java.time.LocalDate

/**
 * Servisní připomínky podle najetých km a/nebo měsíců. Logika bez Androidu – datum jako
 * [LocalDate] (žádné problémy s časovým pásmem), km jako celé číslo.
 */
object Maintenance {

    enum class Status { UNKNOWN, OK, SOON, OVERDUE }

    /**
     * Jedna servisní položka. [key] identifikuje vestavěnou položku (popisek je pak ve
     * strings.xml), u vlastní položky je null a popisek je v [customLabel].
     * [lastKm] a [lastDate] null = servis ještě nezadaný (stav [Status.UNKNOWN]).
     * [intervalKm] nebo [intervalMonths] – aspoň jedno musí být nastavené; platí, co nastane dřív.
     */
    data class Item(
        val key: String?,
        val customLabel: String = "",
        val intervalKm: Int? = null,
        val intervalMonths: Int? = null,
        val lastKm: Int? = null,
        val lastDate: LocalDate? = null,
    ) {
        /** Zbývající km do dalšího servisu podle [currentKm], nebo null bez posledního servisu nebo km intervalu. */
        fun remainingKm(currentKm: Int): Int? {
            val km = intervalKm ?: return null
            val last = lastKm ?: return null
            return (last + km - currentKm).coerceAtLeast(0)
        }

        /** Datum dalšího servisu podle měsíčního intervalu, nebo null bez posledního servisu nebo intervalu. */
        fun dueDate(): LocalDate? {
            val months = intervalMonths ?: return null
            val last = lastDate ?: return null
            return last.plusMonths(months.toLong())
        }

        fun status(currentKm: Int, today: LocalDate): Status {
            if (lastKm == null && lastDate == null) return Status.UNKNOWN
            val km = remainingKm(currentKm)
            val due = dueDate()
            if (km == null && due == null) return Status.UNKNOWN

            val kmOverdue = km != null && currentKm >= (lastKm ?: 0) + (intervalKm ?: 0)
            val dateOverdue = due != null && !today.isBefore(due)
            if (kmOverdue || dateOverdue) return Status.OVERDUE

            // Brzy: zbývá < 10 % intervalu nebo < 500 km, u data do 30 dnů
            val kmSoon = km != null && intervalKm != null && (km <= 500 || km * 10 <= intervalKm)
            val dateSoon = due != null && !today.isBefore(due.minusDays(30))
            return if (kmSoon || dateSoon) Status.SOON else Status.OK
        }
    }

    /** Odhad aktuálního stavu tachometru: [baseKm] k [baseDate] plus vzdálenost zaznamenaných jízd po tomto datu. */
    fun estimateOdometer(baseKm: Int, baseDate: LocalDate, rides: List<Pair<LocalDate, Double>>): Int {
        val addedMeters = rides.filter { it.first.isAfter(baseDate) }.sumOf { it.second }
        return baseKm + (addedMeters / 1000.0).toInt()
    }
}
