package com.medical.dosely.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.room.util.TableInfo
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyTheme
import org.w3c.dom.Text

// CUSTOM COMPONENTS
@Composable
fun DoselyTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder,
            color = DoselyColors.PrimaryText80) },
        shape = RoundedCornerShape(28.dp),
        visualTransformation =
            if (isPassword) PasswordVisualTransformation()
            else VisualTransformation.None,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = DoselyColors.PrimaryText,
            unfocusedBorderColor = DoselyColors.PrimaryText,
            focusedLabelColor = DoselyColors.PrimaryText,
            unfocusedLabelColor = DoselyColors.PrimaryText,
            focusedContainerColor = DoselyColors.Neutral,
            unfocusedContainerColor = DoselyColors.Neutral
        )
    )
}

@Composable
fun DoselyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(28.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = DoselyColors.Secondary,
            contentColor = DoselyColors.SecondaryText,
            disabledContainerColor = DoselyColors.Secondary.copy(alpha = 0.5f),
            disabledContentColor = DoselyColors.SecondaryText.copy(alpha = 0.7f)

        ),
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        Text(text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            ))
    }
}

// PREVIEW
@Preview(showBackground = true, name = "Text Field - Username")
@Composable
fun DoselyTextFieldPreview() {
    DoselyTheme {
        Column(modifier = Modifier
            .background(DoselyColors.Neutral)
            .padding(16.dp)
        ) {
            DoselyTextField(
                value = "",
                onValueChange = {},
                label = "E-Mail",
                placeholder = "Enter your e-mail"
            )
        }
    }
}

@Preview(showBackground = true, name = "Text Field - Password")
@Composable
fun DoselyTextFieldPasswordPreview() {
    DoselyTheme {
        Column(modifier = Modifier
            .background(DoselyColors.Neutral)
            .padding(16.dp)
        ) {
            DoselyTextField(
                value = "secretvalue",
                onValueChange = {},
                label = "Password",
                placeholder = "Enter your password",
                isPassword = true
            )
        }
    }
}

@Preview(showBackground = true, name = "Button - Enabled")
@Composable
fun DoselyButtonPreview(){
    DoselyTheme { 
        Column(modifier = Modifier
            .background(DoselyColors.Neutral)
            .padding(16.dp)
        ) {
            DoselyButton(
                text = "SIGN IN",
                onClick = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "Button - Disabled")
@Composable
fun DoselyButtonDisabledPreview(){
    DoselyTheme {
        Column(modifier = Modifier
            .background(DoselyColors.Neutral)
            .padding(16.dp)
        ) {
            DoselyButton(
                text = "SIGN IN ...",
                onClick = {},
                enabled = false
            )
        }
    }
}

