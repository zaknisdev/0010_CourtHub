package com.zaknis.courthub.navigation

import android.net.Uri
import com.zaknis.courthub.data.local.Role
import com.zaknis.courthub.data.remote.dto.UserDto

/** Semua route aplikasi. [pattern] dipakai saat mendaftarkan layar di NavHost. */
sealed class Route(val pattern: String) {

    data object Splash : Route("splash")
    data object Onboarding : Route("onboarding")
    data object Register : Route("register")
    data object BerandaPengurus : Route("beranda_pengurus")
    data object BerandaAnggota : Route("beranda_anggota")
    data object Profil : Route("profil")
    data object MemberList : Route("member_list")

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

    data object Login : Route("login?pesan={pesan}") {
        const val ARG_PESAN = "pesan"
        fun create(pesan: String? = null) =
            if (pesan == null) "login" else "login?pesan=${Uri.encode(pesan)}"
    }

    data object GantiPassword : Route("ganti_password?wajib={wajib}") {
        const val ARG_WAJIB = "wajib"
        fun create(wajib: Boolean) = "ganti_password?wajib=$wajib"
    }

    data object SegeraHadir : Route("segera_hadir/{judul}") {
        const val ARG_JUDUL = "judul"
        fun create(judul: String) = "segera_hadir/${Uri.encode(judul)}"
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
