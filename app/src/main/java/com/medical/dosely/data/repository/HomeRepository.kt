package com.medical.dosely.data.repository

import com.medical.dosely.data.remote.DoseLogDto
import com.medical.dosely.data.remote.DoseLogInsert
import com.medical.dosely.data.remote.DoseLogUpdate
import com.medical.dosely.data.remote.MedicationInsert
import com.medical.dosely.data.remote.ScheduleInsert
import com.medical.dosely.data.remote.SupabaseApi
import com.medical.dosely.data.remote.MedicationDetailDto
import com.medical.dosely.data.remote.ProfileDetailDto
import com.medical.dosely.data.remote.MedicationUpdate
import com.medical.dosely.data.remote.ScheduleDto
import com.medical.dosely.data.remote.ScheduleEnd
import java.time.OffsetDateTime
import com.medical.dosely.data.remote.StockDto
import com.medical.dosely.data.remote.StockUpdate
import java.time.LocalDate
import java.time.ZoneId
import java.time.Instant
import java.time.LocalTime

class HomeRepository (private val api: SupabaseApi) {

    suspend fun getProfileName(profileId: String): String =
        api.getProfile(idFilter = "eq.$profileId").first().name

    suspend fun getProfileDetails(profileId: String): ProfileDetailDto =
        api.getProfileDetails("eq.$profileId").first()

    suspend fun updateProfile(profileId: String, fields: Map<String, Any>) {
        // Supabase answers "ok" even when a permission rule blocked the change, so check a row came back.
        if (api.updateProfile("eq.$profileId", fields).isEmpty())
            error("Not saved. Check the update permission on the profiles table.")
    }

    suspend fun getProfileIdForUser(userId: String): String? =
        api.getProfilesForUser(userIdFilter = "eq.$userId").firstOrNull()?.id

    suspend fun getDoseLogsForDay(
        profileId: String,
        start: Instant,
        end: Instant
    ): List<DoseLogDto> =
        api.getDoseLogs(
            profileFilter = "eq.$profileId",
            range = "(scheduled_at.gte.$start,scheduled_at.lt.$end)"
        )

    suspend fun markTaken(
        doseLogIds: List<String>,
        takenAt: Instant
    ) {
        api.updateDoseLogs(
            idFilter = "in.(${doseLogIds.joinToString(",")})",
            body = DoseLogUpdate(status = "taken", takenAt = takenAt.toString())
        )
    }

    suspend fun addMedication(
        medication: MedicationInsert,
        days: List<Int>,
        times: List<LocalTime>,
        endDate: LocalDate?
    ) {
        val duplicate = getStock(medication.profileId).any {
            it.name.equals(medication.name, ignoreCase = true) && it.dosage.orEmpty() == medication.dosage
        }
        if (duplicate) error("You already added this medicine.")
        val id = api.insertMedication(medication).first().id
        try {
            api.insertSchedules(times.map {
                ScheduleInsert(id, days, it.toString(), LocalDate.now().toString(), endDate?.toString())
            })
        } catch (e: Exception) {
            api.deleteMedication("eq.$id")
            throw e
        }
    }

    suspend fun restock(id: String, newCount: Double, expiry: LocalDate?) =
        api.updateMedication("eq.$id", StockUpdate(newCount, expiry?.toString()))

    suspend fun deleteMedicine(id: String): List<String> {
        val pending = api.getPendingDoseIds("eq.$id").map { it.id }
        api.deleteDoseLogs("eq.$id")
        api.deleteSchedules("eq.$id")
        api.deleteMedication("eq.$id")
        return pending
    }

    suspend fun getStock(profileId: String): List<StockDto> =
        api.getStock(profileFilter = "eq.$profileId").map { med ->
            // Leave out old schedules that an edit has ended.
            med.copy(schedules = med.schedules.filter {
                it.endDate == null || LocalDate.parse(it.endDate).isAfter(LocalDate.now())
            })
        }

    suspend fun getMedication(id: String): MedicationDetailDto = api.getMedication("eq.$id").first()

    /** Schedules that still apply after today. */
    suspend fun getActiveSchedules(medicationId: String): List<ScheduleDto> =
        api.getMedicationSchedules("eq.$medicationId").filter {
            it.endDate == null || LocalDate.parse(it.endDate).isAfter(LocalDate.now())
        }

    suspend fun updateDetails(profileId: String, id: String, update: MedicationUpdate) {
        val duplicate = getStock(profileId).any {
            it.id != id && it.name.equals(update.name, ignoreCase = true) &&
                    it.dosage.orEmpty() == update.dosage
        }
        if (duplicate) error("You already added this medicine.")
        api.updateDetails("eq.$id", update)
    }

    /**
     * Replaces a medicine's schedule and keeps its history.
     * Returns the ids of removed doses (to cancel their alarms) and the first day of the new times.
     */
    suspend fun changeSchedule(
        profileId: String,
        medicationId: String,
        days: List<Int>,
        times: List<LocalTime>,
        endDate: LocalDate?,
        queuedTaken: Set<String>
    ): Pair<List<String>, LocalDate> {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val now = Instant.now()
        val old = getActiveSchedules(medicationId)

        // If a dose today is already due or taken, start tomorrow so nobody takes it twice.
        val startedToday = getDoseLogsForDay(
            profileId,
            today.atStartOfDay(zone).toInstant(),
            today.plusDays(1).atStartOfDay(zone).toInstant()
        ).any {
            it.medications.id == medicationId && (it.status != "pending" || it.id in queuedTaken ||
                    !OffsetDateTime.parse(it.scheduledAt).toInstant().isAfter(now))
        }
        var start = if (startedToday) today.plusDays(1) else today
        val firstOldStart = old.minOfOrNull { LocalDate.parse(it.startDate) }
        if (firstOldStart != null && firstOldStart.isAfter(start)) start = firstOldStart
        if (endDate != null && endDate.isBefore(start)) error("Choose an end date from $start onwards.")

        // Add the new times first, so a lost connection never leaves the medicine without any.
        api.insertSchedules(times.map {
            ScheduleInsert(medicationId, days, it.toString(), start.toString(), endDate?.toString())
        })

        val removed = mutableListOf<String>()
        for (schedule in old) {
            val ids = api.getScheduleDoseIds(
                "eq.${schedule.id}", "gte.${start.atStartOfDay(zone).toInstant()}"
            ).map { it.id }.filter { it !in queuedTaken }
            if (ids.isNotEmpty()) api.deleteDoses("in.(${ids.joinToString(",")})")
            removed += ids
            if (LocalDate.parse(schedule.startDate).isBefore(start))
                api.endSchedule("eq.${schedule.id}", ScheduleEnd(start.minusDays(1).toString()))
            else api.deleteSchedule("eq.${schedule.id}")
        }
        return removed to start
    }

    suspend fun markMissed(profileId: String, now: Instant) {
        val cutoff = now.minusSeconds(60 * 60)
        val overdue = getDoseLogsForDay(profileId, now.minusSeconds(30L * 24 * 3600), cutoff)
            .filter { it.status == "pending" }
        if (overdue.isNotEmpty()) api.updateDoseLogs(
            idFilter = "in.(${overdue.joinToString(",") { it.id }})",
            body = DoseLogUpdate(status = "missed")
        )
    }

    suspend fun generateDoses(profileId: String, date: LocalDate, zone: ZoneId) {
        val doses = api.getSchedules(profileFilter = "eq.$profileId")
            .filter { s ->
                date.dayOfWeek.value in s.daysOfWeek &&
                        !date.isBefore(LocalDate.parse(s.startDate)) &&
                        (s.endDate == null || !date.isAfter(java.time.LocalDate.parse(s.endDate)))
            }

            .filter { s ->
                val due = date.atTime(LocalTime.parse(s.timeOfDay)).atZone(zone).toInstant()
                s.createdAt == null || !due.isBefore(OffsetDateTime.parse(s.createdAt).toInstant())
            }
            .map { s ->
                DoseLogInsert(
                    medicationId = s.medicationId,
                    scheduleId = s.id,
                    scheduledAt = date.atTime(LocalTime.parse(s.timeOfDay))
                        .atZone(zone).toInstant().toString()
                )
            }

        if(doses.isNotEmpty()) api.insertDoseLogs(doses)
    }
}