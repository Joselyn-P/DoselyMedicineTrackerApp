package com.medical.dosely.ui.screens.calendar

import android.util.Log
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.medical.dosely.BuildConfig
import com.medical.dosely.data.mapper.toEnumOrDefault
import com.medical.dosely.data.remote.DoseLogDto
import com.medical.dosely.data.remote.SupabaseClientProvider
import com.medical.dosely.data.remote.provideSupabaseApi
import com.medical.dosely.data.repository.HomeRepository
import com.medical.dosely.reminders.TakenQueue
import com.medical.dosely.ui.components.DoseStatusIcon
import com.medical.dosely.ui.components.DoselyBottomNavBar
import com.medical.dosely.ui.components.DoselyDestination
import com.medical.dosely.ui.components.MedicationItemRow
import com.medical.dosely.ui.models.DoseStatus
import com.medical.dosely.ui.models.MedicationUI
import com.medical.dosely.ui.models.PillColor
import com.medical.dosely.ui.models.PillShape
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyTypography
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CancellationException
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

internal fun calendarRepository(): HomeRepository {
    val supabase = SupabaseClientProvider.client
    return HomeRepository(provideSupabaseApi(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_KEY) {
        supabase.auth.currentAccessTokenOrNull()
    })
}

private fun DoseLogDto.localTime() =
    OffsetDateTime.parse(scheduledAt).atZoneSameInstant(ZoneId.systemDefault())

private fun bucket(hour: Int) = when (hour) {
    in 5..10 -> "Morning"
    in 11..14 -> "Lunchtime"
    in 15..20 -> "Evening"
    else -> "Night"
}

@Composable
fun CalendarRoute(onNavigate: (DoselyDestination) -> Unit) {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(LocalDate.now()) }
    var editing by remember { mutableStateOf<String?>(null) }
    var profileId by remember { mutableStateOf<String?>(null) }
    var logs by remember { mutableStateOf<List<DoseLogDto>>(emptyList()) }
    var status by remember { mutableStateOf("Loading...") }
    var notice by remember { mutableStateOf("") }
    var reload by remember { mutableIntStateOf(0) }
    val monday = selected.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val queued = remember(logs) { TakenQueue.all(context).keys }

    LaunchedEffect(monday, reload) {
        logs = emptyList()
        status = "Loading..."
        try {
            val auth = SupabaseClientProvider.client.auth
            val repository = calendarRepository()
            val userId = auth.currentUserOrNull()?.id ?: error("Not signed in")
            val id = repository.getProfileIdForUser(userId) ?: error("No profile")
            profileId = id
            val zone = ZoneId.systemDefault()
            logs = repository.getDoseLogsForDay(
                id, monday.atStartOfDay(zone).toInstant(),
                monday.plusDays(7).atStartOfDay(zone).toInstant()
            )
            status = ""
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Calendar", "Load failed", e)
            status = "Couldn't load. Check your connection."
        }
    }

    val medicine = editing
    val profile = profileId
    if (medicine != null && profile != null) {
        EditMedicineScreen(profile, medicine,
            onClose = { editing = null },
            onSaved = { notice = it; editing = null; reload++ })
        return
    }

    fun statusOf(log: DoseLogDto) = if (log.id in queued) "taken" else log.status ?: "pending"
    val byDay = logs.groupBy { it.localTime().toLocalDate() }
    val day = byDay[selected].orEmpty()

    Column(Modifier.fillMaxSize().background(DoselyColors.SecondaryText).statusBarsPadding()) {
        Box(Modifier.weight(1f)) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Calendar", style = DoselyTypography.headlineMedium,
                            fontWeight = FontWeight.Bold, color = DoselyColors.PrimaryText)
                        Text(selected.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                            color = DoselyColors.PrimaryText)
                    }
                    TextButton({ selected = selected.minusWeeks(1) }) {
                        Text("‹ Week", color = DoselyColors.PrimaryText)
                    }
                    TextButton({ selected = selected.plusWeeks(1) }) {
                        Text("Week ›", color = DoselyColors.PrimaryText)
                    }
                }

                Row(Modifier.fillMaxWidth()
                    .background(DoselyColors.Neutral, RoundedCornerShape(28.dp)).padding(8.dp)) {
                    for (i in 0L..6L) {
                        val date = monday.plusDays(i)
                        val states = byDay[date].orEmpty().map { statusOf(it) }
                        val dot = when {
                            date.isAfter(LocalDate.now()) || states.isEmpty() -> Color.Transparent
                            "missed" in states -> DoselyColors.Tertiary
                            states.all { it == "taken" } -> DoselyColors.Ping
                            else -> DoselyColors.PrimaryText
                        }
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(24.dp))
                                .background(if (date == selected) DoselyColors.Primary else Color.Transparent)
                                .clickable { selected = date }.padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(date.dayOfWeek.name.take(1), style = DoselyTypography.labelSmall)
                            Text("${date.dayOfMonth}", fontWeight = FontWeight.Bold)
                            Box(Modifier.padding(top = 4.dp).size(6.dp).background(dot, CircleShape))
                        }
                    }
                }

                if (notice.isNotEmpty()) Text(notice, fontWeight = FontWeight.Bold)

                if (status.isNotEmpty()) {
                    Text(status)
                    if (status != "Loading...") TextButton({ reload++ }) { Text("Try again") }
                } else if (day.isEmpty()) {
                    Text(if (selected.isAfter(LocalDate.now()))
                        "No doses prepared yet. They appear up to 7 days ahead."
                    else "No doses on this day.")
                } else {
                    val taken = day.count { statusOf(it) == "taken" }
                    Column(Modifier.fillMaxWidth()
                        .background(DoselyColors.Neutral, RoundedCornerShape(24.dp)).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("$taken of ${day.size} doses taken", fontWeight = FontWeight.Bold)
                        LinearProgressIndicator(
                            progress = { taken.toFloat() / day.size },
                            modifier = Modifier.fillMaxWidth(),
                            color = DoselyColors.Secondary,
                            trackColor = DoselyColors.SecondaryText
                        )
                    }

                    day.groupBy { bucket(it.localTime().hour) }.forEach { (title, doses) ->
                        Text("$title · ${doses.count { statusOf(it) == "taken" }} of ${doses.size} taken",
                            fontWeight = FontWeight.Bold, color = DoselyColors.PrimaryText)
                        doses.forEach { log ->
                            val med = log.medications
                            val time = log.localTime().format(DateTimeFormatter.ofPattern("HH:mm"))
                            val waiting = if (log.id in queued) " · waiting to sync" else ""
                            MedicationItemRow(
                                medication = MedicationUI(
                                    id = med.id, name = med.name, dose = med.dosage,
                                    instructions = "$time · ${med.instructions.orEmpty()}$waiting",
                                    pillShape = (med.pillShape ?: "capsule").toEnumOrDefault(PillShape.CAPSULE),
                                    pillColor = (med.pillColor ?: "blue").toEnumOrDefault(PillColor.BLUE),
                                    doseLogId = log.id
                                ),
                                modifier = Modifier.clickable { notice = ""; editing = med.id },
                                trailing = {
                                    when (statusOf(log)) {
                                        "taken" -> DoseStatusIcon(DoseStatus.TAKEN)
                                        "missed" -> DoseStatusIcon(DoseStatus.MISSED)
                                        else -> Box(Modifier.size(36.dp)
                                            .border(2.dp, DoselyColors.PrimaryText, CircleShape))
                                    }
                                }
                            )
                        }
                    }
                }
            }
            FloatingActionButton(
                onClick = { onNavigate(DoselyDestination.Scanner) },
                modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
                shape = CircleShape,
                containerColor = DoselyColors.Tertiary
            ) { Text("+", style = DoselyTypography.headlineMedium, color = DoselyColors.PrimaryText) }
        }
        DoselyBottomNavBar(DoselyDestination.Calendar, onNavigate)
    }
}