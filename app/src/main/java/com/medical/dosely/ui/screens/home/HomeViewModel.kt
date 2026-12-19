package com.medical.dosely.ui.screens.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medical.dosely.data.mapper.toHomeUiState
import com.medical.dosely.data.repository.HomeRepository
import com.medical.dosely.ui.models.HomeUiState
import com.medical.dosely.ui.models.ReminderGroupUI
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class HomeViewModel (
    private val repository: HomeRepository,
    private val profileId: String
): ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            while (true) {
                refresh()
                delay(60_000)

            }
        }
    }

    var onSnooze: (List<String>) -> Unit = {}

    fun refresh() {
        viewModelScope.launch {
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val start = today.atStartOfDay(zone).toInstant()
            val end = today.plusDays(1).atStartOfDay(zone).toInstant()

            try {
                repository.markMissed(profileId, Instant.now())
            } catch (e: Exception) {
                Log.e("HomeViewModel", "Failed to mark missed doses", e)
            }

            try {
                val name = repository.getProfileName(profileId)
                val logs = repository.getDoseLogsForDay(profileId, start, end)

                _uiState.value = logs.toHomeUiState(name, zone)
            } catch (e: Exception) {
                Log.e("HomeViewModel", "Failed to load home data", e)
            }
        }
    }


    fun confirmDose(group: ReminderGroupUI) {
        viewModelScope.launch {
            try {

                repository.markTaken(group.medication.map { it.doseLogId }, Instant.now())
                refresh()
            } catch (e: Exception) {
                Log.e("HomeViewModel", "Failed to confirm dose", e)
            }
        }
    }

    fun snooze(group: ReminderGroupUI) {
        onSnooze(group.medication.map { it.doseLogId })
    }
}