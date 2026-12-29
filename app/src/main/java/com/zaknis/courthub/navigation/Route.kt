package com.zaknis.courthub.navigation

import android.net.Uri
import com.zaknis.courthub.data.local.Role
import com.zaknis.courthub.data.model.ScopeAnalisis
import com.zaknis.courthub.data.remote.dto.UserDto

/** Semua route aplikasi. [pattern] dipakai saat mendaftarkan layar di NavHost. */
sealed class Route(val pattern: String) {

    data object Splash : Route("splash")
    data object Onboarding : Route("onboarding")
    data object Register : Route("register")
    data object BerandaPengurus : Route("beranda_pengurus")
    data object BerandaAnggota : Route("beranda_anggota")
    data object Profil : Route("profil")

    /** Tab Pendaftar langsung terbuka kalau `pendaftar` = true. */
    data object MemberList : Route("member_list?pendaftar={pendaftar}") {
        const val ARG_PENDAFTAR = "pendaftar"
        fun create(pendaftar: Boolean = false) = "member_list?pendaftar=$pendaftar"
    }

    data object MemberDetail : Route("member_detail/{id}") {
        const val ARG_ID = "id"
        fun create(id: Int) = "member_detail/$id"
    }

    /** Tanpa id = tambah anggota, dengan id = ubah anggota. */
    data object MemberForm : Route("member_form?id={id}") {
        const val ARG_ID = "id"
        const val ID_BARU = -1
        fun create(id: Int? = null) = if (id == null) "member_form" else "member_form?id=$id"
    }

    data object Schedule : Route("schedule")

    data object ScheduleDetail : Route("schedule_detail/{id}") {
        const val ARG_ID = "id"
        fun create(id: Int) = "schedule_detail/$id"
    }

    /** Tanpa id = tambah jadwal, dengan id = ubah jadwal. */
    data object ScheduleForm : Route("schedule_form?id={id}") {
        const val ARG_ID = "id"
        const val ID_BARU = -1
        fun create(id: Int? = null) = if (id == null) "schedule_form" else "schedule_form?id=$id"
    }

    /** Rekap dan riwayat sesi untuk Pengurus. */
    data object AttendanceRecap : Route("attendance_recap")

    data object AttendanceSession : Route("attendance_session/{id}") {
        const val ARG_ID = "id"
        fun create(id: Int) = "attendance_session/$id"
    }

    /** Presensi milik user yang login. */
    data object AttendanceHome : Route("attendance_home")
    data object ScanQr : Route("scan_qr")

    data object MatchList : Route("match_list")

    data object MatchDetail : Route("match_detail/{id}") {
        const val ARG_ID = "id"
        fun create(id: Int) = "match_detail/$id"
    }

    /** Tanpa id = tambah pertandingan, dengan id = ubah pertandingan. */
    data object MatchForm : Route("match_form?id={id}") {
        const val ARG_ID = "id"
        const val ID_BARU = -1
        fun create(id: Int? = null) = if (id == null) "match_form" else "match_form?id=$id"
    }

    data object MatchRoster : Route("match_roster/{id}") {
        const val ARG_ID = "id"
        fun create(id: Int) = "match_roster/$id"
    }

    data object MatchScore : Route("match_score/{id}") {
        const val ARG_ID = "id"
        fun create(id: Int) = "match_score/$id"
    }

    data object MatchStats : Route("match_stats/{matchId}") {
        const val ARG_ID = "matchId"
        fun create(matchId: Int) = "match_stats/$matchId"
    }

    /** Leaderboard untuk semua peran; daftar dan pencarian pemain hanya untuk Pengurus. */
    data object StatHub : Route("stat_hub")

    data object PlayerStats : Route("player_stats/{userId}") {
        const val ARG_ID = "userId"
        fun create(userId: Int) = "player_stats/$userId"
    }

    /** Statistik milik user yang login. */
    data object MyStats : Route("my_stats")

    /** Tagihan dan rekap kas untuk Pengurus. */
    data object FeeHub : Route("fee_hub")

    /** Tanpa id = buat tagihan, dengan id = ubah tagihan. */
    data object FeeForm : Route("fee_form?id={id}") {
        const val ARG_ID = "id"
        const val ID_BARU = -1
        fun create(id: Int? = null) = if (id == null) "fee_form" else "fee_form?id=$id"
    }

    data object FeeDetail : Route("fee_detail/{id}") {
        const val ARG_ID = "id"
        fun create(id: Int) = "fee_detail/$id"
    }

    /** Iuran milik user yang login. */
    data object MyFees : Route("my_fees")

    data object AiEvaluation : Route("ai_evaluation/{userId}") {
        const val ARG_USER_ID = "userId"
        fun create(userId: Int) = "ai_evaluation/$userId"
    }

    /** Tanpa userId = pemain dipilih di layarnya. [ARG_SCOPE] berisi kode ScopeAnalisis. */
    data object AiTraining : Route("ai_training?userId={userId}&scope={scope}") {
        const val ARG_USER_ID = "userId"
        const val ARG_SCOPE = "scope"
        const val TANPA_USER = -1
        fun create(scope: ScopeAnalisis, userId: Int = TANPA_USER) =
            "ai_training?userId=$userId&scope=${scope.kode}"
    }

    data object AiStartingFive : Route("ai_starting_five/{matchId}") {
        const val ARG_MATCH_ID = "matchId"
        fun create(matchId: Int) = "ai_starting_five/$matchId"
    }

    /** Pusat analisis untuk Pengurus. */
    data object AiHub : Route("ai_hub")

    /** Satu hasil dari riwayat, hanya untuk dibaca. */
    data object AiAnalysis : Route("ai_analysis/{id}") {
        const val ARG_ID = "id"
        fun create(id: Int) = "ai_analysis/$id"
    }

    /** Buat laporan dan daftar file CSV, untuk Pengurus. */
    data object Report : Route("report")

    /** Isi satu file laporan di perangkat. */
    data object ReportViewer : Route("report_viewer/{nama}") {
        const val ARG_NAMA = "nama"
        fun create(namaFile: String) = "report_viewer/${Uri.encode(namaFile)}"
    }

    data object Notifications : Route("notifications")
    data object NotificationSettings : Route("notification_settings")

    data object Login : Route("login?pesan={pesan}") {
        const val ARG_PESAN = "pesan"
        fun create(pesan: String? = null) =
            if (pesan == null) "login" else "login?pesan=${Uri.encode(pesan)}"
    }

    data object GantiPassword : Route("ganti_password?wajib={wajib}") {
        const val ARG_WAJIB = "wajib"
        fun create(wajib: Boolean) = "ganti_password?wajib=$wajib"
    }

    companion object {
        /** Tujuan setelah sesi dipastikan valid (dari Login maupun Splash). */
        fun setelahLogin(user: UserDto): String = when {
            user.harusGantiPassword -> GantiPassword.create(wajib = true)
            user.role == Role.PENGURUS -> BerandaPengurus.pattern
            else -> BerandaAnggota.pattern
        }
    }
}
