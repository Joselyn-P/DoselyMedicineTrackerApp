package com.medical.dosely

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.medical.dosely.ui.Screens.HomeScreen
import com.medical.dosely.ui.Screens.ViewModels.SignInViewModel
import com.medical.dosely.ui.Screens.SignInScreen
import com.medical.dosely.ui.Screens.SignUpScreen
import com.medical.dosely.ui.Screens.ViewModels.SignUpViewModel
import com.medical.dosely.ui.theme.DoselyTheme
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch

object Routes {
    const val SIGN_IN = "sign_in"
    const val SIGN_UP = "sign_up"
    const val HOME = "home"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        lifecycleScope.launch {
            try {
                val result = SupabaseClientProvider.client
                    .from("profiles")
                    .select()
                Log.d("SupabaseTest", "Success: $result")
            } catch (e: Exception) {
                Log.e("SupabaseTest", "Failed: ${e.message}")
            }
        }

        enableEdgeToEdge()

        setContent {
            DoselyTheme {
                val navController = rememberNavController()

                NavHost(
                    navController = navController,
                    startDestination = Routes.SIGN_IN
                ) {
                    composable(Routes.SIGN_IN) {
                        val authViewModel: SignInViewModel = viewModel()
                        SignInScreen(
                            viewModel = authViewModel,
                            onSignUpClick = { navController.navigate(Routes.SIGN_UP) },
                            onSignInSuccess = {
                                navController.navigate(Routes.HOME) {
                                    popUpTo(Routes.SIGN_IN) {inclusive = true}
                                }
                            }
                        )
                    }

                    composable(Routes.SIGN_UP) {
                        val signUpViewModel: SignUpViewModel = viewModel()
                        SignUpScreen(
                            viewModel = signUpViewModel,
                            onSignInClick = { navController.popBackStack() },
                            onSignUpSuccess = { navController.popBackStack() }
                        )
                    }

                    composable(Routes.HOME) {
                        HomeScreen()
                    }
                }

            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideNavBar()
    }

    private fun hideNavBar() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.navigationBars())
    }
}