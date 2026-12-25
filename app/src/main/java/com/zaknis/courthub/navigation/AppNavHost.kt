package com.zaknis.courthub.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.zaknis.courthub.ui.screen.devtest.DevTestScreen

object Routes {
    const val DEV_TEST = "dev_test"
}

@Composable
fun AppNavHost(navController: NavHostController = rememberNavController()) {
    // TODO(H3): ganti startDestination ke Splash/Login dan hapus layar Tes API.
    NavHost(navController = navController, startDestination = Routes.DEV_TEST) {
        composable(Routes.DEV_TEST) { DevTestScreen() }
    }
}
