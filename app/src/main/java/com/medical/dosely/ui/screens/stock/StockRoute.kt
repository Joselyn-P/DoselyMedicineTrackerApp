package com.medical.dosely.ui.screens.stock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.medical.dosely.BuildConfig
import com.medical.dosely.data.remote.SupabaseClientProvider
import com.medical.dosely.data.remote.provideSupabaseApi
import com.medical.dosely.data.repository.HomeRepository
import com.medical.dosely.reminders.Reminders
import com.medical.dosely.ui.components.DoselyDestination
import com.medical.dosely.ui.theme.DoselyColors
import io.github.jan.supabase.auth.auth

@Composable
fun StockRoute(onNavigate: (DoselyDestination) -> Unit) {
    val context = LocalContext.current.applicationContext
    val supabase = SupabaseClientProvider.client
    val repository = remember {
        HomeRepository(
            provideSupabaseApi(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_KEY) {
                supabase.auth.currentAccessTokenOrNull()
            }
        )
    }
    var profileId by remember { mutableStateOf<String?>(null) }
    var notFound by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        supabase.auth.awaitInitialization()
        val userId = supabase.auth.currentUserOrNull()?.id
        profileId = try {
            userId?.let { repository.getProfileIdForUser(it) }
        } catch (e: Exception) {
            null
        }
        notFound = profileId == null
    }

    val id = profileId
    if (id == null) {
        Box(Modifier.fillMaxSize().background(DoselyColors.SecondaryText), Alignment.Center) {
            if (notFound) Text("No profile found for this account.", color = DoselyColors.PrimaryText)
            else CircularProgressIndicator(color = DoselyColors.Secondary)
        }
        return
    }

    val viewModel: StockViewModel = viewModel(
        key = id,
        factory = viewModelFactory { initializer { StockViewModel(repository, id) } }
    )
    val state by viewModel.state.collectAsState()
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = state.items.find { it.id == selectedId }

    LaunchedEffect(Unit) { viewModel.refresh() }

    if (selected != null) {
        StockDetailScreen(
            item = selected,
            onBack = { selectedId = null },
            onRestock = { amount, expiry -> viewModel.restock(selected, amount, expiry) {} },
            onDelete = {
                viewModel.delete(selected) { ids ->
                    ids.forEach { Reminders.cancel(context, it) }
                    selectedId = null
                }
            }
        )
    } else {
        StockScreen(
            state = state,
            onOpen = { selectedId = it.id },
            onAdd = { onNavigate(DoselyDestination.Scanner) },
            onNavigate = onNavigate
        )
    }
}