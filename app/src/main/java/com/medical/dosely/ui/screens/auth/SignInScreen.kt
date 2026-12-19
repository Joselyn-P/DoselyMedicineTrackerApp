package com.medical.dosely.ui.Screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medical.dosely.ui.Screens.ViewModels.SignInViewModel
import com.medical.dosely.ui.components.DoselyButton
import com.medical.dosely.ui.components.DoselyButtonType
import com.medical.dosely.ui.components.DoselyLogoCircle
import com.medical.dosely.ui.components.DoselyTextField
import com.medical.dosely.ui.theme.DoselyColors
import com.medical.dosely.ui.theme.DoselyTheme

@Composable
fun SignInScreen(
    viewModel: SignInViewModel,
    onSignUpClick: () -> Unit,
    onSignInSuccess: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.isSuccess) {
        if (uiState.isSuccess) onSignInSuccess()
    }

    Box(modifier = Modifier
        .fillMaxSize()
        .background(DoselyColors.Secondary)
    ) {
        Column( // sign in -> button (jarak 80.dp)
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 220.dp)
                .clip(RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp))
                .background(DoselyColors.Neutral)
                .padding(horizontal = 24.dp)
                .padding(top = 90.dp, bottom = 32.dp)
        ) {

            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // SIGN IN Header
                Text("Sign In",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontSize = 50.sp
                    ),
                    color = DoselyColors.PrimaryText)
                Text("Log in to your existing account",
                    color = DoselyColors.Secondary,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Light),
                )
            }

            Column(
                modifier = Modifier
                    .padding(vertical = 24.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Input Fields
                    DoselyTextField(
                        value = uiState.email,
                        onValueChange = viewModel::onEmailChange,
                        label = "Email",
                        placeholder = "Enter your email",
                        isError = uiState.emailError != null,
                        supportingText = uiState.emailError,
                        modifier = Modifier
                            .fillMaxWidth()
                    )
                    DoselyTextField(
                        value = uiState.password,
                        onValueChange = viewModel::onPasswordChange,
                        label = "Password",
                        placeholder = "Enter your password",
                        isPassword = true,
                        isError = uiState.passwordError != null,
                        supportingText = uiState.passwordError,
                        modifier = Modifier
                            .fillMaxWidth()
                    )
                }

                // RememberMe CheckBox & Forgot Password
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
                            Checkbox(
                                checked = uiState.rememberMe,
                                onCheckedChange = viewModel::onRememberMeChange,
                                colors = CheckboxDefaults.colors(
                                    checkedColor = DoselyColors.Secondary,
                                    uncheckedColor = DoselyColors.PrimaryText,
                                    checkmarkColor = DoselyColors.Neutral
                                )
                            )
                        }

                        Text("Remember me",
                            color = DoselyColors.PrimaryText,
                            fontWeight = FontWeight.Light)
                    }

                    Text("Forgot password?",
                        color = DoselyColors.Tertiary,
                        modifier = Modifier
                            .clickable{
                                // NEXT UPDATE: HOOK TO FORGOTPASSWORD SCREEN
                            })
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                uiState.errorMessage?.let {
                    Text(
                        it,
                        color = DoselyColors.Tertiary,
                        modifier = Modifier
                            .padding(bottom = 8.dp)
                    )
                }

                DoselyButton(
                    text = "SIGN IN",
                    onClick = viewModel::signIn,
                    enabled = !uiState.isLoading,
                    modifier = Modifier
                        .fillMaxWidth(),
                    type = DoselyButtonType.Secondary
                )
            }

            Spacer(modifier = Modifier
                .weight(1f))

            Row(
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                Text("Don't have an account?",
                    color = DoselyColors.PrimaryText,
                    fontWeight = FontWeight.Light)

                Text("Sign Up",
                    color = DoselyColors.Tertiary,
                    fontWeight = FontWeight.Light,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier
                        .clickable{
                            onSignUpClick()
                        })
            }
        }

        Box(
            modifier = Modifier
                .offset(y = 150.dp)
                .align(Alignment.TopCenter)
        ) {
            DoselyLogoCircle()
        }
    }
}


@Preview(showBackground = true, showSystemUi = true)
@Composable
fun SignInScreenPreview() {
    DoselyTheme {
        SignInScreen(
            viewModel = SignInViewModel(),
            onSignUpClick = {},
            onSignInSuccess = {}
        )
    }
}