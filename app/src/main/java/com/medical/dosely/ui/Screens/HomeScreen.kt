package com.medical.dosely.ui.Screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import com.medical.dosely.ui.Screens.ViewModels.SignInViewModel
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyTheme
import com.medical.dosely.ui.theme.DoselyTypography

@Composable
fun HomeScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DoselyColors.Neutral),
        contentAlignment = Alignment.Center
    ) {
        Text("HOME PAGE",
            style = MaterialTheme.typography.headlineLarge.copy(
                fontSize = 50.sp
            ),
            color = DoselyColors.PrimaryText)
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun HomeScreenPreview() {
    DoselyTheme {
        HomeScreen()
    }
}