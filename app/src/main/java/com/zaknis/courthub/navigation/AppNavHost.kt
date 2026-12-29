package com.zaknis.courthub.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.zaknis.courthub.R
import com.zaknis.courthub.data.local.Role
import com.zaknis.courthub.data.local.UserSummary
import com.zaknis.courthub.data.model.ScopeAnalisis
import com.zaknis.courthub.data.repository.toSummary
import com.zaknis.courthub.di.AppContainer
import com.zaknis.courthub.ui.screen.ai.AiHubScreen
import com.zaknis.courthub.ui.screen.ai.AnalysisDetailScreen
import com.zaknis.courthub.ui.screen.ai.EvaluationScreen
import com.zaknis.courthub.ui.screen.ai.StartingFiveScreen
import com.zaknis.courthub.ui.screen.ai.TrainingScreen
import com.zaknis.courthub.ui.screen.attendance.AttendanceHomeScreen
import com.zaknis.courthub.ui.screen.attendance.AttendanceRecapScreen
import com.zaknis.courthub.ui.screen.attendance.ScanQrScreen
import com.zaknis.courthub.ui.screen.attendance.SessionScreen
import com.zaknis.courthub.ui.screen.beranda.BerandaAnggotaScreen
import com.zaknis.courthub.ui.screen.beranda.BerandaPengurusScreen
import com.zaknis.courthub.ui.screen.fee.FeeDetailScreen
import com.zaknis.courthub.ui.screen.fee.FeeFormScreen
import com.zaknis.courthub.ui.screen.fee.FeeHubScreen
import com.zaknis.courthub.ui.screen.fee.MyFeesScreen
import com.zaknis.courthub.ui.screen.gantipassword.GantiPasswordScreen
import com.zaknis.courthub.ui.screen.login.LoginScreen
import com.zaknis.courthub.ui.screen.match.MatchDetailScreen
import com.zaknis.courthub.ui.screen.match.MatchFormScreen
import com.zaknis.courthub.ui.screen.match.MatchListScreen
import com.zaknis.courthub.ui.screen.match.RosterPickerScreen
import com.zaknis.courthub.ui.screen.match.ScoreInputScreen
import com.zaknis.courthub.ui.screen.member.MemberDetailScreen
import com.zaknis.courthub.ui.screen.member.MemberFormScreen
import com.zaknis.courthub.ui.screen.member.MemberListScreen
import com.zaknis.courthub.ui.screen.notifikasi.NotificationScreen
import com.zaknis.courthub.ui.screen.notifikasi.NotificationSettingsScreen
import com.zaknis.courthub.ui.screen.onboarding.OnboardingScreen
import com.zaknis.courthub.ui.screen.profil.ProfilScreen
import com.zaknis.courthub.ui.screen.register.RegisterScreen
import com.zaknis.courthub.ui.screen.report.ReportScreen
import com.zaknis.courthub.ui.screen.report.ReportViewerScreen
import com.zaknis.courthub.ui.screen.schedule.ScheduleDetailScreen
import com.zaknis.courthub.ui.screen.schedule.ScheduleFormScreen
import com.zaknis.courthub.ui.screen.schedule.ScheduleScreen
import com.zaknis.courthub.ui.screen.splash.SplashResult
import com.zaknis.courthub.ui.screen.splash.SplashScreen
import com.zaknis.courthub.ui.screen.stat.PlayerStatScreen
import com.zaknis.courthub.ui.screen.stat.StatHubScreen
import com.zaknis.courthub.ui.screen.stat.StatInputScreen
import kotlinx.coroutines.launch


/** Layar dengan FAB atau tombol tetap di bawah. */
private val LAYAR_DENGAN_TOMBOL_BAWAH = setOf(
    Route.MemberList.pattern,
    Route.Schedule.pattern,
    Route.AttendanceSession.pattern,
    Route.MatchList.pattern,
    Route.MatchRoster.pattern,
    Route.MatchStats.pattern,
    Route.FeeHub.pattern,
)

private val LAYAR_SEBELUM_BERANDA = setOf(
    Route.Splash.pattern,
    Route.Onboarding.pattern,
    Route.Login.pattern,
    Route.Register.pattern,
    Route.GantiPassword.pattern,
)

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

    fun showActionMessage(message: String, aksi: String, onAksi: () -> Unit) {
        snackbarHostState.currentSnackbarData?.dismiss()
        scope.launch {
            val hasil = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = aksi,
                // Dengan aksi, bawaannya tampil terus sampai ditutup.
                duration = SnackbarDuration.Long,
            )
            if (hasil == SnackbarResult.ActionPerformed) onAksi()
        }
    }

    val pesanSesiBerakhir = stringResource(R.string.umum_sesi_berakhir)
    LaunchedEffect(container, navController) {
        container.sessionExpired.collect {
            navController.navigateToLogin()
            showSnackbar(pesanSesiBerakhir)
        }
    }

    val layar by navController.currentBackStackEntryAsState()
    val route = layar?.destination?.route
    val bukaNotifikasi by container.bukaNotifikasi.collectAsStateWithLifecycle()
    LaunchedEffect(bukaNotifikasi, route) {
        // Notifikasi yang diketuk saat aplikasi mati menunggu Splash atau Login selesai dulu.
        if (bukaNotifikasi && route != null && route !in LAYAR_SEBELUM_BERANDA) {
            container.bukaNotifikasi.value = false
            navController.navigateSekali(Route.Notifications.pattern)
        }
    }

    @Composable
    fun Guard(
        role: String? = null,
        izin: (UserSummary) -> Boolean = { true },
        content: @Composable () -> Unit,
    ) = SessionGuard(
        currentUser = container.authRepository.currentUser,
        role = role,
        onBelumLogin = { navController.navigateToLogin() },
        onRoleTidakSesuai = { navController.navigateAsRoot(Route.BerandaAnggota.pattern) },
        izin = izin,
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
                    onLoggedIn = { navController.navigateAsRoot(Route.setelahLogin(it.toSummary())) },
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
                val pesanBerhasil = stringResource(R.string.password_berhasil_diganti)
                GantiPasswordScreen(
                    wajib = entry.arguments?.getBoolean(Route.GantiPassword.ARG_WAJIB) ?: false,
                    onBack = dropUnlessResumed { navController.popBackStack() },
                    onBerhasil = {
                        navController.navigateToLogin()
                        showSnackbar(pesanBerhasil)
                    },
                    onKeluar = { navController.navigateToLogin() },
                )
            }
            composable(Route.BerandaPengurus.pattern) {
                Guard(Role.PENGURUS) {
                    BerandaPengurusScreen(
                        onAnggota = dropUnlessResumed {
                            navController.navigate(Route.MemberList.create())
                        },
                        onPendaftar = dropUnlessResumed {
                            navController.navigate(Route.MemberList.create(pendaftar = true))
                        },
                        onJadwal = dropUnlessResumed {
                            navController.navigate(Route.Schedule.pattern)
                        },
                        onDetailJadwal = {
                            navController.navigateSekali(Route.ScheduleDetail.create(it))
                        },
                        onPresensi = dropUnlessResumed {
                            navController.navigate(Route.AttendanceRecap.pattern)
                        },
                        onSesi = { navController.navigateSesi(it) },
                        onPertandingan = dropUnlessResumed {
                            navController.navigate(Route.MatchList.pattern)
                        },
                        onDetailPertandingan = {
                            navController.navigateSekali(Route.MatchDetail.create(it))
                        },
                        onStatistik = dropUnlessResumed {
                            navController.navigate(Route.StatHub.pattern)
                        },
                        onIuran = dropUnlessResumed {
                            navController.navigate(Route.FeeHub.pattern)
                        },
                        onAnalisisAi = dropUnlessResumed {
                            navController.navigate(Route.AiHub.pattern)
                        },
                        onLaporan = dropUnlessResumed {
                            navController.navigate(Route.Report.pattern)
                        },
                        onNotifikasi = dropUnlessResumed {
                            navController.navigate(Route.Notifications.pattern)
                        },
                        onPengaturanNotifikasi = {
                            navController.navigate(Route.NotificationSettings.pattern)
                        },
                        onProfil = dropUnlessResumed {
                            navController.navigate(Route.Profil.pattern)
                        },
                        onGantiPassword = {
                            navController.navigate(Route.GantiPassword.create(wajib = false))
                        },
                        onLoggedOut = { navController.navigateToLogin() },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(Route.BerandaAnggota.pattern) {
                Guard {
                    BerandaAnggotaScreen(
                        onJadwal = dropUnlessResumed {
                            navController.navigate(Route.Schedule.pattern)
                        },
                        onDetailJadwal = {
                            navController.navigateSekali(Route.ScheduleDetail.create(it))
                        },
                        onPresensi = dropUnlessResumed {
                            navController.navigate(Route.AttendanceHome.pattern)
                        },
                        onPertandingan = dropUnlessResumed {
                            navController.navigate(Route.MatchList.pattern)
                        },
                        onDetailPertandingan = {
                            navController.navigateSekali(Route.MatchDetail.create(it))
                        },
                        onStatistik = dropUnlessResumed {
                            navController.navigate(Route.MyStats.pattern)
                        },
                        onLeaderboard = dropUnlessResumed {
                            navController.navigate(Route.StatHub.pattern)
                        },
                        onIuran = dropUnlessResumed {
                            navController.navigate(Route.MyFees.pattern)
                        },
                        onEvaluasiAi = {
                            navController.navigateSekali(Route.AiEvaluation.create(it))
                        },
                        onNotifikasi = dropUnlessResumed {
                            navController.navigate(Route.Notifications.pattern)
                        },
                        onPengaturanNotifikasi = {
                            navController.navigate(Route.NotificationSettings.pattern)
                        },
                        onProfil = dropUnlessResumed {
                            navController.navigate(Route.Profil.pattern)
                        },
                        onGantiPassword = {
                            navController.navigate(Route.GantiPassword.create(wajib = false))
                        },
                        onLoggedOut = { navController.navigateToLogin() },
                    )
                }
            }
            composable(Route.Profil.pattern) {
                Guard {
                    ProfilScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onGantiPassword = dropUnlessResumed {
                            navController.navigate(Route.GantiPassword.create(wajib = false))
                        },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(
                Route.MemberList.pattern,
                arguments = listOf(
                    navArgument(Route.MemberList.ARG_PENDAFTAR) {
                        type = NavType.BoolType
                        defaultValue = false
                    }
                ),
            ) {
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
            composable(Route.Schedule.pattern) {
                Guard {
                    ScheduleScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onDetail = { id ->
                            navController.navigate(Route.ScheduleDetail.create(id)) {
                                launchSingleTop = true
                            }
                        },
                        onTambah = dropUnlessResumed {
                            navController.navigate(Route.ScheduleForm.create())
                        },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(
                Route.ScheduleDetail.pattern,
                arguments = listOf(
                    navArgument(Route.ScheduleDetail.ARG_ID) { type = NavType.IntType }
                ),
            ) { entry ->
                val id = entry.arguments?.getInt(Route.ScheduleDetail.ARG_ID)
                Guard {
                    ScheduleDetailScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onUbah = dropUnlessResumed {
                            navController.navigate(Route.ScheduleForm.create(id))
                        },
                        onSesi = { navController.navigateSesi(it) },
                        onDihapus = { pesan ->
                            navController.popBackStack()
                            showActionMessage(pesan)
                        },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(
                Route.ScheduleForm.pattern,
                arguments = listOf(
                    navArgument(Route.ScheduleForm.ARG_ID) {
                        type = NavType.IntType
                        defaultValue = Route.ScheduleForm.ID_BARU
                    }
                ),
            ) {
                Guard(Role.PENGURUS) {
                    ScheduleFormScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onSelesai = { pesan ->
                            navController.popBackStack()
                            showActionMessage(pesan)
                        },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(Route.AttendanceRecap.pattern) {
                Guard(Role.PENGURUS) {
                    AttendanceRecapScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onSesi = { navController.navigateSesi(it) },
                        onPresensiSaya = dropUnlessResumed {
                            navController.navigate(Route.AttendanceHome.pattern)
                        },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(
                Route.AttendanceSession.pattern,
                arguments = listOf(
                    navArgument(Route.AttendanceSession.ARG_ID) { type = NavType.IntType }
                ),
            ) {
                Guard(Role.PENGURUS) {
                    SessionScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(Route.AttendanceHome.pattern) {
                Guard {
                    AttendanceHomeScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onScan = dropUnlessResumed {
                            navController.navigate(Route.ScanQr.pattern)
                        },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(Route.ScanQr.pattern) {
                Guard {
                    ScanQrScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        // AttendanceHomeScreen memuat ulang datanya setiap kali tampil.
                        onSelesai = dropUnlessResumed { navController.popBackStack() },
                    )
                }
            }
            composable(Route.MatchList.pattern) {
                Guard {
                    MatchListScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onDetail = { id ->
                            navController.navigate(Route.MatchDetail.create(id)) {
                                launchSingleTop = true
                            }
                        },
                        onTambah = dropUnlessResumed {
                            navController.navigate(Route.MatchForm.create())
                        },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(
                Route.MatchDetail.pattern,
                arguments = listOf(
                    navArgument(Route.MatchDetail.ARG_ID) { type = NavType.IntType }
                ),
            ) { entry ->
                val id = checkNotNull(entry.arguments).getInt(Route.MatchDetail.ARG_ID)
                Guard {
                    MatchDetailScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onUbah = dropUnlessResumed {
                            navController.navigate(Route.MatchForm.create(id))
                        },
                        onRoster = dropUnlessResumed {
                            navController.navigate(Route.MatchRoster.create(id))
                        },
                        onSkor = dropUnlessResumed {
                            navController.navigate(Route.MatchScore.create(id))
                        },
                        onStatistik = dropUnlessResumed {
                            navController.navigate(Route.MatchStats.create(id))
                        },
                        onSaranStarter = dropUnlessResumed {
                            navController.navigate(Route.AiStartingFive.create(id))
                        },
                        onDihapus = { pesan ->
                            navController.popBackStack()
                            showActionMessage(pesan)
                        },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(
                Route.MatchForm.pattern,
                arguments = listOf(
                    navArgument(Route.MatchForm.ARG_ID) {
                        type = NavType.IntType
                        defaultValue = Route.MatchForm.ID_BARU
                    }
                ),
            ) {
                Guard(Role.PENGURUS) {
                    MatchFormScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onSelesai = { pesan ->
                            navController.popBackStack()
                            showActionMessage(pesan)
                        },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(
                Route.MatchRoster.pattern,
                arguments = listOf(
                    navArgument(Route.MatchRoster.ARG_ID) { type = NavType.IntType }
                ),
            ) {
                Guard(Role.PENGURUS) {
                    RosterPickerScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onSelesai = { pesan ->
                            navController.popBackStack()
                            showActionMessage(pesan)
                        },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(
                Route.MatchScore.pattern,
                arguments = listOf(
                    navArgument(Route.MatchScore.ARG_ID) { type = NavType.IntType }
                ),
            ) { entry ->
                val id = checkNotNull(entry.arguments).getInt(Route.MatchScore.ARG_ID)
                Guard(Role.PENGURUS) {
                    ScoreInputScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onRoster = dropUnlessResumed {
                            navController.navigate(Route.MatchRoster.create(id))
                        },
                        onSelesai = { pesan ->
                            navController.popBackStack()
                            showActionMessage(pesan)
                        },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(
                Route.MatchStats.pattern,
                arguments = listOf(
                    navArgument(Route.MatchStats.ARG_ID) { type = NavType.IntType }
                ),
            ) {
                Guard(Role.PENGURUS) {
                    StatInputScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(Route.StatHub.pattern) {
                Guard {
                    val user by container.authRepository.currentUser
                        .collectAsStateWithLifecycle(initialValue = null)
                    StatHubScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        // Anggota hanya bisa menekan namanya sendiri.
                        onPemain = { id ->
                            val route = if (user?.role == Role.PENGURUS) {
                                Route.PlayerStats.create(id)
                            } else {
                                Route.MyStats.pattern
                            }
                            navController.navigate(route) { launchSingleTop = true }
                        },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(
                Route.PlayerStats.pattern,
                arguments = listOf(
                    navArgument(Route.PlayerStats.ARG_ID) { type = NavType.IntType }
                ),
            ) {
                Guard(Role.PENGURUS) {
                    PlayerStatScreen(
                        isSaya = false,
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onEvaluasi = { navController.navigateSekali(Route.AiEvaluation.create(it)) },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(Route.MyStats.pattern) {
                Guard {
                    PlayerStatScreen(
                        isSaya = true,
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onEvaluasi = { navController.navigateSekali(Route.AiEvaluation.create(it)) },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(Route.FeeHub.pattern) {
                Guard(Role.PENGURUS) {
                    FeeHubScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onDetail = { id ->
                            navController.navigate(Route.FeeDetail.create(id)) {
                                launchSingleTop = true
                            }
                        },
                        onBuat = dropUnlessResumed {
                            navController.navigate(Route.FeeForm.create())
                        },
                        onIuranSaya = dropUnlessResumed {
                            navController.navigate(Route.MyFees.pattern)
                        },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(
                Route.FeeForm.pattern,
                arguments = listOf(
                    navArgument(Route.FeeForm.ARG_ID) {
                        type = NavType.IntType
                        defaultValue = Route.FeeForm.ID_BARU
                    }
                ),
            ) {
                Guard(Role.PENGURUS) {
                    FeeFormScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onSelesai = { pesan ->
                            navController.popBackStack()
                            showActionMessage(pesan)
                        },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(
                Route.FeeDetail.pattern,
                arguments = listOf(
                    navArgument(Route.FeeDetail.ARG_ID) { type = NavType.IntType }
                ),
            ) { entry ->
                val id = checkNotNull(entry.arguments).getInt(Route.FeeDetail.ARG_ID)
                Guard(Role.PENGURUS) {
                    FeeDetailScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onUbah = dropUnlessResumed {
                            navController.navigate(Route.FeeForm.create(id))
                        },
                        onDihapus = { pesan ->
                            navController.popBackStack()
                            showActionMessage(pesan)
                        },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(Route.MyFees.pattern) {
                Guard {
                    MyFeesScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(Route.AiHub.pattern) {
                Guard(Role.PENGURUS) {
                    AiHubScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onLatihanTim = dropUnlessResumed {
                            navController.navigate(Route.AiTraining.create(ScopeAnalisis.TIM))
                        },
                        onEvaluasi = { navController.navigateSekali(Route.AiEvaluation.create(it)) },
                        onStartingFive = {
                            navController.navigateSekali(Route.AiStartingFive.create(it))
                        },
                        onHasil = { navController.navigateSekali(Route.AiAnalysis.create(it)) },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(
                Route.AiEvaluation.pattern,
                arguments = listOf(
                    navArgument(Route.AiEvaluation.ARG_USER_ID) { type = NavType.IntType }
                ),
            ) { entry ->
                val id = checkNotNull(entry.arguments).getInt(Route.AiEvaluation.ARG_USER_ID)
                Guard(izin = { it.role == Role.PENGURUS || it.id == id }) {
                    val user by container.authRepository.currentUser
                        .collectAsStateWithLifecycle(initialValue = null)
                    EvaluationScreen(
                        isSaya = user?.id == id,
                        onLatihan = dropUnlessResumed {
                            navController.navigate(
                                Route.AiTraining.create(ScopeAnalisis.PEMAIN, id)
                            )
                        },
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(
                Route.AiTraining.pattern,
                arguments = listOf(
                    navArgument(Route.AiTraining.ARG_USER_ID) {
                        type = NavType.IntType
                        defaultValue = Route.AiTraining.TANPA_USER
                    },
                    navArgument(Route.AiTraining.ARG_SCOPE) {
                        type = NavType.StringType
                        nullable = true
                    },
                ),
            ) { entry ->
                val id = checkNotNull(entry.arguments).getInt(Route.AiTraining.ARG_USER_ID)
                val scopeTim =
                    entry.arguments?.getString(Route.AiTraining.ARG_SCOPE) == ScopeAnalisis.TIM.kode
                val idSendiri = { user: UserSummary ->
                    id == Route.AiTraining.TANPA_USER || id == user.id
                }
                Guard(izin = { it.role == Role.PENGURUS || (!scopeTim && idSendiri(it)) }) {
                    TrainingScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(
                Route.AiStartingFive.pattern,
                arguments = listOf(
                    navArgument(Route.AiStartingFive.ARG_MATCH_ID) { type = NavType.IntType }
                ),
            ) {
                Guard(Role.PENGURUS) {
                    StartingFiveScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(
                Route.AiAnalysis.pattern,
                arguments = listOf(
                    navArgument(Route.AiAnalysis.ARG_ID) { type = NavType.IntType }
                ),
            ) {
                Guard(Role.PENGURUS) {
                    AnalysisDetailScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                    )
                }
            }
            composable(Route.Report.pattern) {
                Guard(Role.PENGURUS) {
                    val onBuka = { nama: String ->
                        navController.navigateSekali(Route.ReportViewer.create(nama))
                    }
                    val buka = stringResource(R.string.umum_buka)
                    ReportScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onBuka = onBuka,
                        onPesan = ::showActionMessage,
                        onTersimpan = { pesan, nama ->
                            showActionMessage(pesan, aksi = buka) { onBuka(nama) }
                        },
                    )
                }
            }
            composable(
                Route.ReportViewer.pattern,
                arguments = listOf(
                    navArgument(Route.ReportViewer.ARG_NAMA) { type = NavType.StringType }
                ),
            ) {
                Guard(Role.PENGURUS) {
                    ReportViewerScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                    )
                }
            }
            composable(Route.Notifications.pattern) {
                Guard {
                    NotificationScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onPengaturan = dropUnlessResumed {
                            navController.navigate(Route.NotificationSettings.pattern)
                        },
                        onPesan = ::showActionMessage,
                    )
                }
            }
            composable(Route.NotificationSettings.pattern) {
                Guard {
                    NotificationSettingsScreen(
                        onBack = dropUnlessResumed { navController.popBackStack() },
                        onPesan = ::showActionMessage,
                    )
                }
            }
        }

        val adaTombolBawah = route in LAYAR_DENGAN_TOMBOL_BAWAH
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .imePadding()
                // Snackbar tampil di atas tombol supaya tidak menutupinya.
                .padding(bottom = if (adaTombolBawah) 80.dp else 0.dp),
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

private fun NavController.navigateSesi(id: Int) {
    navigate(Route.AttendanceSession.create(id)) { launchSingleTop = true }
}

private fun NavController.navigateSekali(route: String) {
    navigate(route) { launchSingleTop = true }
}
