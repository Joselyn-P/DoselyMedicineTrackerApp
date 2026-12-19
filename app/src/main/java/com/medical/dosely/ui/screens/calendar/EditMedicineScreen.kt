package com.medical.dosely.ui.screens.calendar

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.medical.dosely.data.remote.MedicationUpdate
import com.medical.dosely.reminders.Reminders
import com.medical.dosely.reminders.TakenQueue
import com.medical.dosely.ui.components.DoselyButton
import com.medical.dosely.ui.components.DoselyButtonType
import com.medical.dosely.ui.components.DoselyTextField
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyTypography
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

private data class Plan(val days: Set<Int>, val times: List<LocalTime>, val end: LocalDate?)

@Composable
fun EditMedicineScreen(
    profileId: String,
    medicationId: String,
    onClose: () -> Unit,
    onSaved: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var strength by remember { mutableStateOf("") }
    var form by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("") }
    var perDose by remember { mutableStateOf("1") }
    var original by remember { mutableStateOf<Plan?>(null) }
    var plan by remember { mutableStateOf(Plan(emptySet(), emptyList(), null)) }
    var mixedDays by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    BackHandler(enabled = !saving) { onClose() }

    LaunchedEffect(medicationId) {
        try {
            val repository = calendarRepository()
            val med = repository.getMedication(medicationId)
            val schedules = repository.getActiveSchedules(medicationId)
            name = med.name
            strength = med.dosage.orEmpty()
            form = med.form.orEmpty()
            instructions = med.instructions.orEmpty()
            perDose = med.pillsPerDose.toString()
            mixedDays = schedules.map { it.daysOfWeek.toSet() }.distinct().size > 1
            plan = Plan(
                schedules.flatMap { it.daysOfWeek }.toSet(),
                schedules.map { LocalTime.parse(it.timeOfDay) }.distinct().sorted(),
                schedules.firstOrNull()?.endDate?.let { LocalDate.parse(it) }
            )
            original = plan
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("EditMedicine", "Load failed", e)
            error = "Couldn't load this medicine. Go back and try again."
        }
    }

    fun save() {
        val amount = perDose.toDoubleOrNull()
        val changed = plan != original
        if (name.isBlank() || amount == null || amount <= 0 ||
            (changed && (plan.days.isEmpty() || plan.times.isEmpty()))) {
            error = "Add a name, a valid amount, and at least one day and time."
            return
        }
        saving = true
        error = ""
        scope.launch {
            try {
                val repository = calendarRepository()
                repository.updateDetails(profileId, medicationId, MedicationUpdate(
                    name.trim(), strength.trim(), form.trim(), instructions.trim(), amount))
                var message = "Saved."
                if (changed) {
                    val (removed, start) = repository.changeSchedule(
                        profileId, medicationId, plan.days.sorted(), plan.times, plan.end,
                        TakenQueue.all(context).keys)
                    removed.forEach { Reminders.cancel(context, it) }
                    if (start.isAfter(LocalDate.now())) message = "Saved. New times start on $start."
                }
                runCatching { Reminders.sync(context, repository, profileId) }.onFailure {
                    Log.e("EditMedicine", "Reminder update failed", it)
                    message = "Saved, but open Home to update your reminders."
                }
                onSaved(message)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("EditMedicine", "Save failed", e)
                error = if (e is IllegalStateException) e.message.orEmpty()
                else "Couldn't save everything. Check your connection and try again."
                saving = false
            }
        }
    }

    Column(
        Modifier.fillMaxSize().background(DoselyColors.Neutral).safeDrawingPadding()
            .verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Edit medicine", style = DoselyTypography.headlineSmall, fontWeight = FontWeight.Bold)

        if (original == null) {
            Text(error.ifEmpty { "Loading..." })
            DoselyButton("BACK", onClick = onClose, type = DoselyButtonType.Outline)
            return@Column
        }

        val full = Modifier.fillMaxWidth()
        DoselyTextField(name, { name = it }, "Medicine name", "Medicine name", full)
        DoselyTextField(strength, { strength = it }, "Strength", "20 mg", full)
        DoselyTextField(form, { form = it }, "Form", "Tablet", full)
        DoselyTextField(instructions, { instructions = it }, "Instructions", "Take after meals", full)
        DoselyTextField(perDose, { perDose = it }, "Amount per dose", "1", full)

        Text("Schedule", fontWeight = FontWeight.Bold)
        if (mixedDays) Text("This medicine has different times on different days. " +
                "If you change the schedule, every time will use the days selected here.")
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            "MTWTFSS".forEachIndexed { i, letter ->
                val on = i + 1 in plan.days
                Box(
                    Modifier.weight(1f).aspectRatio(1f).clip(CircleShape)
                        .background(if (on) DoselyColors.PrimaryText else DoselyColors.SecondaryText)
                        .clickable {
                            plan = plan.copy(days = if (on) plan.days - (i + 1) else plan.days + (i + 1))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("$letter", color = if (on) DoselyColors.Neutral else DoselyColors.PrimaryText,
                        fontWeight = FontWeight.Bold)
                }
            }
        }
        plan.times.forEach { time ->
            DoselyButton("$time  ·  REMOVE", type = DoselyButtonType.Outline,
                onClick = { plan = plan.copy(times = plan.times - time) })
        }
        DoselyButton("+ ADD TIME", type = DoselyButtonType.Outline, onClick = {
            TimePickerDialog(context, { _, h, m ->
                plan = plan.copy(times = (plan.times + LocalTime.of(h, m)).distinct().sorted())
            }, 8, 0, false).show()
        })
        DoselyButton("END DATE: ${plan.end ?: "NONE"}", type = DoselyButtonType.Outline, onClick = {
            val from = plan.end ?: LocalDate.now()
            DatePickerDialog(context, { _, y, m, d ->
                plan = plan.copy(end = LocalDate.of(y, m + 1, d))
            }, from.year, from.monthValue - 1, from.dayOfMonth).show()
        })
        if (plan.end != null) TextButton({ plan = plan.copy(end = null) }) { Text("Remove end date") }

        Text("Changes apply to upcoming doses. Your history stays.")
        if (error.isNotEmpty()) Text(error, color = DoselyColors.TertiaryDark)
        DoselyButton("SAVE CHANGES", onClick = { save() }, enabled = !saving, type = DoselyButtonType.Ping)
        DoselyButton("CANCEL", onClick = onClose, enabled = !saving, type = DoselyButtonType.Outline)
    }
}