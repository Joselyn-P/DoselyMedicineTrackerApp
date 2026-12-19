package com.medical.dosely.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyTheme
import com.medical.dosely.ui.theme.DoselyTypography


enum class ReminderHeaderStyle {
    Pill,
    Neutral,
    Success,
    Warning
}

@Composable
fun ReminderGroupHeader (
    title: String,
    modifier: Modifier = Modifier,
    leadingDot: Boolean = false,
    trailingText: String? = null,
    trailingStyle: ReminderHeaderStyle = ReminderHeaderStyle.Neutral
) {
    Row(
        modifier = modifier
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingDot) {
                Box(
                    Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(DoselyColors.Ping)
                )

                Spacer(Modifier.width(8.dp))
            }

            Text(
                text = title,
                style = DoselyTypography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = DoselyColors.PrimaryText
            )
        }

        if (trailingText != null) {
            val textColor = when (trailingStyle) {
                ReminderHeaderStyle.Pill -> DoselyColors.PrimaryText80
                ReminderHeaderStyle.Neutral -> DoselyColors.PrimaryText80
                ReminderHeaderStyle.Success -> DoselyColors.PingDark
                ReminderHeaderStyle.Warning -> DoselyColors.TertiaryDark
            }

            val textModifier = if (trailingStyle == ReminderHeaderStyle.Pill) {
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(DoselyColors.Ping)
                    .padding(
                        horizontal = 10.dp,
                        vertical = 3.dp)
            } else {
                Modifier
            }

            Text(
                text = trailingText,
                style = DoselyTypography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                modifier = textModifier
            )
        }


    }
}





@Preview(showBackground = true, backgroundColor = 0xFFEFCFBA, name = "Reminder Group Headers")
@Composable
private fun ReminderGroupHeaderPreview() {
    DoselyTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ReminderGroupHeader(
                title = "Evening Medicine",
                leadingDot = true,
                trailingText = "Due at 19:30",
                trailingStyle = ReminderHeaderStyle.Pill
            )
            ReminderGroupHeader(
                title = "Night Medicine",
                trailingText = "Due at 21:00",
                trailingStyle = ReminderHeaderStyle.Neutral
            )
            ReminderGroupHeader(
                title = "Morning Medicine",
                trailingText = "1 of 1 Taken",
                trailingStyle = ReminderHeaderStyle.Success
            )
            ReminderGroupHeader(
                title = "Lunchtime Medicine",
                trailingText = "1 of 2 Taken",
                trailingStyle = ReminderHeaderStyle.Warning
            )
        }
    }
}