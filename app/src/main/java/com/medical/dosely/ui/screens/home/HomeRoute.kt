package com.medical.dosely.ui.screens.home

import android.Manifest
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.medical.dosely.reminders.Reminders
import java.time.LocalDate
import java.time.ZoneId
import androidx.lifecycle.viewmodel.compose.viewModel
import com.medical.dosely.BuildConfig
import com.medical.dosely.data.remote.SupabaseClientProvider
import com.medical.dosely.data.remote.provideSupabaseApi
import com.medical.dosely.data.repository.HomeRepository
import com.medical.dosely.ui.components.DoselyDestination
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyTypography
import io.github.jan.supabase.auth.auth

@Composable
fun HomeRoute(onNavigate: (DoselyDestination) -> Unit) {
    val supabase = SupabaseClientProvider.client

    val repository = remember {
        HomeRepository(
            provideSupabaseApi(
                supabaseUrl = BuildConfig.SUPABASE_URL,
                anonKey = BuildConfig.SUPABASE_KEY,
                accessToken = { supabase.auth.currentAccessTokenOrNull() }
            )
        )
    }

    var profileId by remember { mutableStateOf<String?>(null) }
    var notFound by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        supabase.auth.awaitInitialization()
        val userId = supabase.auth.currentUserOrNull()?.id
        val foundId = try {
            userId?.let { repository.getProfileIdForUser(it) }
        } catch (e: Exception) {
            Log.e("DoselyProfile", "Profile request failed", e)
            null
        }
        if (foundId != null) {
            try {
                repository.generateDoses(foundId, LocalDate.now(), ZoneId.systemDefault())
            } catch (e: Exception) {
                Log.e("DoseGenerator", "Generation failed", e)
            }
        }
        profileId = foundId
        notFound = foundId == null
    }

    val id = profileId
    when {
        id != null -> {
            val viewModel: HomeViewModel = viewModel(
                key = id,
                factory = HomeViewModelFactory(repository, id)
            )
            viewModel.onSnooze = { ids ->
                ids.forEach { Reminders.snooze(context.applicationContext, it) }
                Toast.makeText(context, "Reminding you in 15 minutes", Toast.LENGTH_SHORT).show()
            }
            val state by viewModel.uiState.collectAsState()
            LaunchedEffect(state) {
                try {
                    Reminders.sync(context.applicationContext, repository, id)
                } catch (e: Exception) {
                    Log.e("Reminders", "Sync failed", e)
                }
            }
            HomeScreen(viewModel = viewModel, onNavigate = onNavigate)
        }

        notFound -> Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DoselyColors.SecondaryText),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No profile found for this account.",
                style = DoselyTypography.bodyMedium,
                color = DoselyColors.PrimaryText
            )
        }

        else -> Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DoselyColors.SecondaryText),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = DoselyColors.Secondary)
        }
    }
}