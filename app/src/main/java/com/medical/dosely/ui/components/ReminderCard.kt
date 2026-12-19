package com.medical.dosely.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.medical.dosely.ui.models.MedicationUI
import com.medical.dosely.ui.models.PillColor
import com.medical.dosely.ui.models.PillShape
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyTheme

@Composable
fun ReminderCard(
    medications: List<MedicationUI>,
    modifier: Modifier = Modifier,
    onConfirm: (() -> Unit)? = null,
    onSnooze: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(24.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = DoselyColors.PrimaryText80,
                spotColor = DoselyColors.PrimaryText80
            )
            .background(DoselyColors.Neutral, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        medications.forEach {
            MedicationItemContent(it)
        }

        Spacer(Modifier.height(8.dp))

        if (onConfirm != null && onSnooze != null) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DoselyButton(
                    text = "CONFIRM DOSE TAKEN",
                    onClick = onConfirm,
                    modifier = Modifier.height(44.dp),
                    type = DoselyButtonType.Ping
                )
                DoselyButton(
                    text = "SNOOZE 15 MINUTES",
                    onClick = onSnooze,
                    modifier = Modifier.height(44.dp),
                    type = DoselyButtonType.Outline
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "Reminder Cards")
@Composable
private fun ReminderCardPreview() {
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

    DoselyTheme {
        Column(
            modifier = Modifier
                .background(DoselyColors.SecondaryText)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            ReminderCard(
                medications = listOf(atorvastatin, amoxicillin),
                onConfirm = {},
                onSnooze = {}
            )

            MedicationItemRow(melatonin)
        }
    }
}
