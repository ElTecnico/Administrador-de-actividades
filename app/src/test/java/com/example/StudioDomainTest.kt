package com.example

import com.example.data.local.InitialSeedData
import com.example.data.local.MonthlyPaymentEntity
import com.example.domain.StudioDomain
import com.example.domain.TrafficLightCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudioDomainTest {

    @Test
    fun `seed data creates rooms, activities, templates and deduplicated students`() {
        val seed = InitialSeedData.create(todayIso = "2026-12-05", ym = "2026-12")
        assertEquals(2, seed.rooms.size)
        assertEquals(7, seed.rooms.first().capacity)
        assertEquals(3, seed.activities.size)
        assertTrue(seed.templates.isNotEmpty())
        assertTrue(seed.students.isNotEmpty())
        assertTrue(seed.students.any { it.isCustomPlan && it.customPrice == 48000 })
    }

    @Test
    fun `traffic light returns GREEN, YELLOW on day 9, RED on day 12, PENDING_EARLY on day 2`() {
        val seed = InitialSeedData.create(todayIso = "2026-12-05", ym = "2026-12")
        val student = seed.students.first()

        // Paid -> GREEN
        val paid = MonthlyPaymentEntity(
            ym = "2026-12",
            studentId = student.id,
            paid = true,
            paidAmount = 36000,
            paidAt = "2026-12-05",
            method = "Efectivo",
            amount = 36000
        )
        val greenTl = StudioDomain.getTrafficLight(
            student = student,
            ym = "2026-12",
            payment = paid,
            settings = seed.settings,
            rooms = seed.rooms,
            activities = seed.activities
        )
        assertEquals(TrafficLightCode.GREEN, greenTl.code)

        // Day 9 at 12:00 vs Day 10 at 23:59:59 -> ~36 hours left <= 40 -> YELLOW
        val yellowTl = StudioDomain.getTrafficLight(
            student = student,
            ym = "2026-12",
            payment = null,
            settings = seed.settings.copy(simulatedDay = 9),
            rooms = seed.rooms,
            activities = seed.activities
        )
        assertEquals(TrafficLightCode.YELLOW, yellowTl.code)

        // Day 12 -> overdue -> RED
        val redTl = StudioDomain.getTrafficLight(
            student = student,
            ym = "2026-12",
            payment = null,
            settings = seed.settings.copy(simulatedDay = 12),
            rooms = seed.rooms,
            activities = seed.activities
        )
        assertEquals(TrafficLightCode.RED, redTl.code)

        // Day 2 -> early pending -> PENDING_EARLY
        val earlyTl = StudioDomain.getTrafficLight(
            student = student,
            ym = "2026-12",
            payment = null,
            settings = seed.settings.copy(simulatedDay = 2),
            rooms = seed.rooms,
            activities = seed.activities
        )
        assertEquals(TrafficLightCode.PENDING_EARLY, earlyTl.code)
    }

    @Test
    fun `custom combo price overrides standard weekly plan fee`() {
        val seed = InitialSeedData.create(todayIso = "2026-12-05", ym = "2026-12")
        val customStudent = seed.students.first { it.isCustomPlan && it.customPrice == 48000 }
        val fee = StudioDomain.getStudentFee(customStudent, seed.rooms, seed.activities)
        assertEquals(48000, fee)
    }
}
