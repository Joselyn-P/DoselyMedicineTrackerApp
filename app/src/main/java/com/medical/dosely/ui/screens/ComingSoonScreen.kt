package com.medical.dosely.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.medical.dosely.ui.components.DoselyBottomNavBar
import com.medical.dosely.ui.components.DoselyDestination
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyTypography

// Placeholder for tabs that ar not built yet, so the bottom bar can be tested.
@Composable
fun ComingSoonScreen(
    tab: DoselyDestination,
    onNavigate: (DoselyDestination) -> Unit
) {
    Scaffold(
        containerColor = DoselyColors.SecondaryText,
        bottomBar = { DoselyBottomNavBar(current = tab, onNavigate = onNavigate) }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "${tab.label} is coming soon",
                style = DoselyTypography.titleMedium,
                color = DoselyColors.PrimaryText
            )
        }
    }
}
