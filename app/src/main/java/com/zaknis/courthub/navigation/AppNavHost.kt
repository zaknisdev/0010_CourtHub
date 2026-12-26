package com.zaknis.courthub.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.zaknis.courthub.data.local.Role
import com.zaknis.courthub.di.AppContainer
import com.zaknis.courthub.ui.screen.beranda.BerandaAnggotaScreen
import com.zaknis.courthub.ui.screen.beranda.BerandaPengurusScreen
import com.zaknis.courthub.ui.screen.gantipassword.GantiPasswordScreen
import com.zaknis.courthub.ui.screen.login.LoginScreen
import com.zaknis.courthub.ui.screen.member.MemberDetailScreen
import com.zaknis.courthub.ui.screen.member.MemberFormScreen
import com.zaknis.courthub.ui.screen.member.MemberListScreen
import com.zaknis.courthub.ui.screen.onboarding.OnboardingScreen
import com.zaknis.courthub.ui.screen.register.RegisterScreen
import com.zaknis.courthub.ui.screen.segerahadir.SegeraHadirScreen
import com.zaknis.courthub.ui.screen.splash.SplashResult
import com.zaknis.courthub.ui.screen.splash.SplashScreen
import kotlinx.coroutines.launch

private const val MSG_SESI_BERAKHIR = "Sesi berakhir, silakan login ulang"
private const val MSG_PASSWORD_DIGANTI = "Password berhasil diganti, silakan login kembali"

@Composable
fun AppNavHost(
    container: AppContainer,
    navController: NavHostController = rememberNavController(),
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun showSnackbar(message: String) {
        scope.launch {
            // Pesan yang sama tidak perlu antre dua kali.
            if (snackbarHostState.currentSnackbarData?.visuals?.message != message) {
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    /** Hasil aksi: langsung menggantikan pesan sebelumnya, juga kalau isinya sama. */
    fun showActionMessage(message: String) {
        snackbarHostState.currentSnackbarData?.dismiss()
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    LaunchedEffect(container, navController) {
        container.sessionExpired.collect {
            navController.navigateToLogin()
            showSnackbar(MSG_SESI_BERAKHIR)
        }
    }

    @Composable
    fun Guard(role: String? = null, content: @Composable () -> Unit) = SessionGuard(
        currentUser = container.authRepository.currentUser,
        role = role,
        onBelumLogin = { navController.navigateToLogin() },
        onRoleTidakSesuai = { navController.navigateAsRoot(Route.BerandaAnggota.pattern) },
        content = content,
    )

    Box(Modifier.fillMaxSize()) {
        NavHost(navController = navController, startDestination = Route.Splash.pattern) {
            composable(Route.Splash.pattern) {
                SplashScreen(onResult = { result ->
                    when (result) {
                        is SplashResult.SudahLogin ->
                            navController.navigateAsRoot(Route.setelahLogin(result.user))
                        is SplashResult.KeLogin -> navController.navigateToLogin(result.pesan)
                        SplashResult.KeOnboarding ->
                            navController.navigateAsRoot(Route.Onboarding.pattern)
                    }
                })
            }
            composable(Route.Onboarding.pattern) {
                OnboardingScreen(onSelesai = { navController.navigateToLogin() })
            }
            composable(
                Route.Login.pattern,
                arguments = listOf(
                    navArgument(Route.Login.ARG_PESAN) {
                        type = NavType.StringType
                        nullable = true
                    }
                ),
            ) {
                LoginScreen(
                    onLoggedIn = { navController.navigateAsRoot(Route.setelahLogin(it)) },
                    onDaftar = dropUnlessResumed { navController.navigate(Route.Register.pattern) },
                )
            }
            composable(Route.Register.pattern) {
                RegisterScreen(onBack = dropUnlessResumed { navController.popBackStack() })
            }
            composable(
                Route.GantiPassword.pattern,
                arguments = listOf(
                    navArgument(Route.GantiPassword.ARG_WAJIB) {
                        type = NavType.BoolType
                        defaultValue = false
                    }
                ),
            ) { entry ->
                GantiPasswordScreen(
                    wajib = entry.arguments?.getBoolean(Route.GantiPassword.ARG_WAJIB) ?: false,
                    onBack = dropUnlessResumed { navController.popBackStack() },
                    onBerhasil = {
                        navController.navigateToLogin()
                        showSnackbar(MSG_PASSWORD_DIGANTI)
                    },
                    onKeluar = { navController.navigateToLogin() },
                )
            }
            composable(Route.BerandaPengurus.pattern) {
                Guard(Role.PENGURUS) {
                    BerandaPengurusScreen(
                        onAnggota = dropUnlessResumed {
                            navController.navigate(Route.MemberList.pattern)
                        },
                        onSegeraHadir = { navController.navigateSegeraHadir(it) },
                        onGantiPassword = {
                            navController.navigate(Route.GantiPassword.create(wajib = false))
                        },
                        onLoggedOut = { navController.navigateToLogin() },
                    )
                }
            }
            composable(Route.BerandaAnggota.pattern) {
                Guard {
                    BerandaAnggotaScreen(
                        onSegeraHadir = { navController.navigateSegeraHadir(it) },
                        onGantiPassword = {
                            navController.navigate(Route.GantiPassword.create(wajib = false))
                        },
                        onLoggedOut = { navController.navigateToLogin() },
                    )
                }
            }
            composable(Route.MemberList.pattern) {
                Guard(Role.PENGURUS) {
                    MemberListScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onDetail = { id ->
                            navController.navigate(Route.MemberDetail.create(id)) {
                                launchSingleTop = true
                            }
                        },
                        onTambah = dropUnlessResumed {
                            navController.navigate(Route.MemberForm.create())
                        },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(
                Route.MemberDetail.pattern,
                arguments = listOf(
                    navArgument(Route.MemberDetail.ARG_ID) { type = NavType.IntType }
                ),
            ) { entry ->
                val id = entry.arguments?.getInt(Route.MemberDetail.ARG_ID)
                Guard(Role.PENGURUS) {
                    MemberDetailScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onUbah = dropUnlessResumed {
                            navController.navigate(Route.MemberForm.create(id))
                        },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(
                Route.MemberForm.pattern,
                arguments = listOf(
                    navArgument(Route.MemberForm.ARG_ID) {
                        type = NavType.IntType
                        defaultValue = Route.MemberForm.ID_BARU
                    }
                ),
            ) {
                Guard(Role.PENGURUS) {
                    MemberFormScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onSelesai = { pesan ->
                            navController.popBackStack()
                            showActionMessage(pesan)
                        },
                    )
                }
            }
            composable(Route.SegeraHadir.pattern) { entry ->
                SegeraHadirScreen(
                    judul = entry.arguments?.getString(Route.SegeraHadir.ARG_JUDUL).orEmpty(),
                    onBack = dropUnlessResumed { navController.popBackStack() },
                )
            }
        }

        val entry by navController.currentBackStackEntryAsState()
        val isMemberList = entry?.destination?.route == Route.MemberList.pattern
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
                // Di daftar anggota ada FAB, jadi Snackbar tampil di atasnya.
                .padding(bottom = if (isMemberList) 80.dp else 0.dp),
        )
    }
}

/** Membuka [route] sebagai satu-satunya layar di back stack. */
private fun NavController.navigateAsRoot(route: String) {
    navigate(route) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}

/**
 * Diabaikan kalau sudah di Login. Satu kejadian (mis. sesi berakhir) bisa memanggil ini dari
 * beberapa tempat: event sessionExpired, SessionGuard, dan layar yang sedang aktif.
 */
private fun NavController.navigateToLogin(pesan: String? = null) {
    if (currentDestination?.route == Route.Login.pattern) return
    navigateAsRoot(Route.Login.create(pesan))
}

private fun NavController.navigateSegeraHadir(judul: String) {
    navigate(Route.SegeraHadir.create(judul)) { launchSingleTop = true }
}
