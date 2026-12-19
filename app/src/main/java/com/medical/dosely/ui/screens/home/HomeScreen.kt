package com.medical.dosely.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.medical.dosely.ui.components.NotificationsSheet
import com.medical.dosely.ui.models.NotificationType
import com.medical.dosely.ui.models.NotificationUI
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.medical.dosely.ui.components.CompletedMedicationCard
import com.medical.dosely.ui.components.DoselyBottomNavBar
import com.medical.dosely.ui.components.DoselyDestination
import com.medical.dosely.ui.components.DoselyProgressHeader
import com.medical.dosely.ui.components.DoselyTopBar
import com.medical.dosely.ui.components.ReminderCard
import com.medical.dosely.ui.components.ReminderGroupHeader
import com.medical.dosely.ui.components.ReminderHeaderStyle
import com.medical.dosely.ui.models.CompletedGroupUI
import com.medical.dosely.ui.models.CompletedMedicationUI
import com.medical.dosely.ui.models.DoseStatus
import com.medical.dosely.ui.models.HomeUiState
import com.medical.dosely.ui.models.MedicationUI
import com.medical.dosely.ui.models.PillColor
import com.medical.dosely.ui.models.PillShape
import com.medical.dosely.ui.models.ReminderGroupUI
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyTheme
import com.medical.dosely.ui.theme.DoselyTypography
import java.time.LocalTime

//STATEFUL
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigate: (DoselyDestination) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    HomeContent(
        state = state,
        onConfirm = viewModel::confirmDose,
        onSnooze = viewModel::snooze,
        onNavigate = onNavigate
    )
}




//STATELESS
@Composable
fun HomeContent(
    state: HomeUiState,
    onConfirm: (ReminderGroupUI) -> Unit,
    onSnooze: (ReminderGroupUI) -> Unit,
    onNavigate: (DoselyDestination) -> Unit
) {

    var showNotifications by remember { mutableStateOf(false) }
    var readIds by remember { mutableStateOf(setOf<String>()) }
    val notifications = remember(state, readIds) { buildNotifications(state, readIds) }
    val greeting = remember { greetingFor(LocalTime.now().hour) }

    Scaffold(
        containerColor = DoselyColors.SecondaryText,
        bottomBar = {
            DoselyBottomNavBar(
                current = DoselyDestination.Home,
                onNavigate = onNavigate
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                DoselyProgressHeader(
                    userName = state.userName,
                    greeting = greeting,
                    taken = state.takenToday,
                    total = state.totalToday,
                    topBar = {
                        DoselyTopBar (
                            hasUnread = notifications.any { it.isUnread },
                            onNotificationClick = { showNotifications = true }
                        )
                    }
                )
            }

            item { SectionTitle("Upcoming Reminders") }

            items(state.upcoming, key = { it.title }) { group ->
                Column(
                    modifier = Modifier
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReminderGroupHeader(
                        title = group.title,
                        leadingDot = group.isNext,
                        trailingText = "Due at ${group.dueTime}",
                        trailingStyle =
                            if (group.isNext) {
                                ReminderHeaderStyle.Pill
                            } else {
                                ReminderHeaderStyle.Neutral
                            }
                    )

                    ReminderCard(
                        medications = group.medication,
                        onConfirm = if (group.isNext) { { onConfirm(group) } } else null,
                        onSnooze = if (group.isNext) { { onSnooze(group) } } else null
                    )
                }
            }

            item { SectionTitle("Completed Reminders") }

            items(state.completed, key = { it.title }) { group ->
                Column(
                    modifier = Modifier
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ReminderGroupHeader(
                        title = group.title,
                        trailingText = "${group.takenCount} of ${group.totalCount} Taken",
                        trailingStyle =
                            if (group.takenCount == group.totalCount) {
                                ReminderHeaderStyle.Success
                            } else {
                                ReminderHeaderStyle.Warning
                            }
                    )

                    group.item.forEach { CompletedMedicationCard(item = it) }
                }
            }
        }
    }

    if (showNotifications) NotificationsSheet(
        notifications = notifications,
        onDismiss = { showNotifications = false },
        onMarkAllRead = { readIds = readIds + notifications.map { it.id } },
        onSeeAll = { showNotifications = false }
    )
}

private fun buildNotifications(state: HomeUiState, readIds: Set<String>): List<NotificationUI> {
    val missed = state.completed.flatMap { it.item }
        .filter { it.status == DoseStatus.MISSED }
        .map {
            val id = "missed-${it.medication.doseLogId}"
            NotificationUI(id, NotificationType.MISSED_DOSE, "Missed dose",
                "${it.medication.name} ${it.medication.dose} was missed today", "Today", id !in readIds)
        }
    val done = if (state.totalToday > 0 && state.upcoming.isEmpty() && missed.isEmpty())
        listOf(NotificationUI("all-taken", NotificationType.ALL_TAKEN, "All doses taken",
            "Nice work, keep it up", "Today", "all-taken" !in readIds)) else emptyList()
    return missed + done
}


@Composable
fun SectionTitle(text: String) {
    Text(
        text = text,
        style = DoselyTypography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = DoselyColors.PrimaryText,
        modifier = Modifier
            .padding(
                horizontal = 20.dp
            )
    )
}

private fun greetingFor(hour: Int): String = when (hour) {
    in 5..11 -> "Good Morning,"
    in 12..16 -> "Good Afternoon,"
    else -> "Good Evening,"
}







@Preview(showBackground = true, name = "Home")
@Composable
private fun HomePreview() {
    val atorvastatin = MedicationUI(
        id = "1", name = "Atorvastatin", dose = "20 mg",
        instructions = "1 Capsule | Take with Dinner",
        pillShape = PillShape.CAPSULE, pillColor = PillColor.BLUE
    )
    val amoxicillin = MedicationUI(
        id = "2", name = "Amoxicillin", dose = "500 mg",
        instructions = "1 Tablet | Take after Dinner",
        pillShape = PillShape.CAPSULE, pillColor = PillColor.RED
    )
    val melatonin = MedicationUI(
        id = "3", name = "Melatonin", dose = "3 mg",
        instructions = "1 Tablet | Take before Bed",
        pillShape = PillShape.LOZENGE, pillColor = PillColor.GREEN
    )
    val metformin = MedicationUI(
        id = "4", name = "Metformin", dose = "500 mg",
        instructions = "1/2 Tablet | Take after Breakfast",
        pillShape = PillShape.CAPSULE, pillColor = PillColor.YELLOW
    )

    DoselyTheme {
        HomeContent(
            state = HomeUiState(
                userName = "Arthur",
                takenToday = 2,
                totalToday = 6,
                upcoming = listOf(
                    ReminderGroupUI("Evening Medicine", "19:30", listOf(atorvastatin, amoxicillin), isNext = true),
                    ReminderGroupUI("Night Medicine", "21:00", listOf(melatonin), isNext = false)
                ),
                completed = listOf(
                    CompletedGroupUI(
                        title = "Morning Medicine",
                        takenCount = 1,
                        totalCount = 1,
                        item = listOf(CompletedMedicationUI(metformin, DoseStatus.TAKEN))
                    )
                )
            ),
            onConfirm = {},
            onSnooze = {},
            onNavigate = {}
        )
    }
}