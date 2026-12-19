package com.medical.dosely.ui.screens.stock

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medical.dosely.data.mapper.toEnumOrDefault
import com.medical.dosely.data.remote.StockDto
import com.medical.dosely.data.repository.HomeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.medical.dosely.ui.models.PillColor
import com.medical.dosely.ui.models.PillShape
import java.time.LocalDate

enum class StockFilter { All, Low, Expiring }

data class StockItem(
    val id: String,
    val name: String,
    val dosage: String,
    val shape: PillShape,
    val color: PillColor,
    val count: Double?,
    val unit: String,
    val daysLeft: Int?,
    val progress: Float,
    val low: Boolean,
    val expiry: LocalDate?,
    val expiringSoon: Boolean,
    val schedule: String,
    val perDose: Double,
    val alertDays: Int?
)

data class StockState(val items: List<StockItem> = emptyList(), val loading: Boolean = true)

class StockViewModel(
    private val repository: HomeRepository,
    private val profileId: String
) : ViewModel() {

    private val _state = MutableStateFlow(StockState())
    val state: StateFlow<StockState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            try {
                val items = repository.getStock(profileId).map { it.toItem() }.sortedBy { it.name.lowercase() }
                _state.value = StockState(items, false)
            } catch (e: Exception) {
                Log.e("StockViewModel", "Failed to load stock", e)
                _state.value = _state.value.copy(loading = false)
            }
        }
    }

    fun restock(item: StockItem, amount: Double, expiry: LocalDate?, onDone: () -> Unit) {
        viewModelScope.launch {
            try {
                repository.restock(item.id, (item.count ?: 0.0) + amount, expiry)
                refresh()
                onDone()
            } catch (e: Exception) {
                Log.e("StockViewModel", "Failed to restock", e)
            }
        }
    }

    fun delete(item: StockItem, onDeleted: (List<String>) -> Unit) {
        viewModelScope.launch {
            try {
                val pendingDoseIds = repository.deleteMedicine(item.id)
                refresh()
                onDeleted(pendingDoseIds)
            } catch (e: Exception) {
                Log.e("StockViewModel", "Failed to delete", e)
            }
        }
    }
}

private fun StockDto.toItem(): StockItem {
    val perDay = pillsPerDose * schedules.sumOf { it.daysOfWeek.size } / 7.0
    val daysLeft = if (pillCount != null && perDay > 0) (pillCount / perDay).toInt() else null
    val expiry = expiryDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val shape = pillShape.toEnumOrDefault(PillShape.TABLET)
    val times = schedules.mapNotNull { it.timeOfDay?.take(5) }.sorted().joinToString(", ")
    val days = schedules.maxOfOrNull { it.daysOfWeek.size } ?: 0
    val dayText = if (days == 7) "Every day" else "$days days a week"
    return StockItem(
        id = id,
        name = name,
        dosage = dosage.orEmpty(),
        shape = shape,
        color = pillColor.toEnumOrDefault(PillColor.BLUE),
        count = pillCount,
        unit = when (shape) {
            PillShape.CAPSULE -> "capsules"
            PillShape.LOZENGE -> "lozenges"
            PillShape.TABLET -> "tablets"
        },
        daysLeft = daysLeft,
        progress = ((daysLeft ?: 0) / 30f).coerceIn(0f, 1f),
        low = refillAlertDays != null && daysLeft != null && daysLeft <= refillAlertDays,
        expiry = expiry,
        expiringSoon = expiry != null && !expiry.isAfter(LocalDate.now().plusDays(60)),
        schedule = if (times.isEmpty()) "No schedule" else "$dayText · $times",
        perDose = pillsPerDose,
        alertDays = refillAlertDays
    )
}

fun Double.clean(): String = if (this % 1.0 == 0.0) toInt().toString() else toString()