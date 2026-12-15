package cz.motonavigace

import cz.motonavigace.Maintenance.Item
import cz.motonavigace.Maintenance.Status
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class MaintenanceTest {

    private val today = LocalDate.of(2026, 12, 15)

    @Test
    fun unknownWithoutLastService() {
        val item = Item(key = "oil", intervalKm = 6000)
        assertEquals(Status.UNKNOWN, item.status(currentKm = 10000, today = today))
    }

    @Test
    fun kmIntervalSoonAndOverdue() {
        val item = Item(key = "oil", intervalKm = 6000, lastKm = 10000)
        assertEquals(Status.SOON, item.status(currentKm = 15600, today = today))
        assertEquals(Status.OVERDUE, item.status(currentKm = 16100, today = today))
        assertEquals(Status.OK, item.status(currentKm = 12000, today = today))
    }

    @Test
    fun monthIntervalOverdue() {
        val item = Item(key = "coolant", intervalMonths = 24, lastDate = LocalDate.of(2024, 12, 1))
        // 2024-12-01 + 24 měsíců = 2026-12-01, dnešek 2026-12-15 je po termínu
        assertEquals(Status.OVERDUE, item.status(currentKm = 0, today = today))
    }

    @Test
    fun monthIntervalSoonWithin30Days() {
        val item = Item(key = "coolant", intervalMonths = 24, lastDate = LocalDate.of(2024, 12, 20))
        // due = 2026-12-20, dnešek 2026-12-15 je v posledních 30 dnech
        assertEquals(Status.SOON, item.status(currentKm = 0, today = today))
    }

    @Test
    fun whicheverComesFirstWins() {
        // km je v pořádku, ale měsíce po termínu
        val item = Item(key = "x", intervalKm = 6000, intervalMonths = 12, lastKm = 10000, lastDate = LocalDate.of(2025, 1, 1))
        assertEquals(Status.OVERDUE, item.status(currentKm = 11000, today = today))
    }

    @Test
    fun remainingKmNeverNegative() {
        val item = Item(key = "oil", intervalKm = 6000, lastKm = 10000)
        assertEquals(0, item.remainingKm(currentKm = 20000))
    }

    @Test
    fun remainingKmNullWithoutLastServiceOrInterval() {
        assertEquals(null, Item(key = "oil", intervalKm = 6000).remainingKm(1000))
        assertEquals(null, Item(key = "oil", lastKm = 1000).remainingKm(1000))
    }

    @Test
    fun odometerEstimateSumsOnlyRidesAfterBaseline() {
        val baseDate = LocalDate.of(2026, 1, 1)
        val rides = listOf(
            LocalDate.of(2025, 12, 1) to 50_000.0, // před základem, nepočítá se
            LocalDate.of(2026, 1, 15) to 120_000.0,
            LocalDate.of(2026, 2, 1) to 80_000.0,
        )
        assertEquals(10200, Maintenance.estimateOdometer(10000, baseDate, rides))
    }

    @Test
    fun odometerEstimateWithNoRides() {
        assertEquals(10000, Maintenance.estimateOdometer(10000, LocalDate.of(2026, 1, 1), emptyList()))
    }
}
