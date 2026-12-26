package com.zaknis.courthub

import com.zaknis.courthub.data.local.Role
import com.zaknis.courthub.data.remote.dto.MemberDto
import com.zaknis.courthub.data.remote.dto.MemberStatus
import com.zaknis.courthub.data.remote.uploadUrl
import com.zaknis.courthub.ui.screen.member.MemberAction
import com.zaknis.courthub.ui.screen.member.MemberField
import com.zaknis.courthub.ui.screen.member.MemberInput
import com.zaknis.courthub.ui.screen.member.availableActions
import com.zaknis.courthub.ui.screen.member.inisial
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.toFieldErrors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MemberRulesTest {

    @Test
    fun `aksi mengikuti status dan role`() {
        assertEquals(
            listOf(
                MemberAction.NONAKTIFKAN,
                MemberAction.JADIKAN_PENGURUS,
                MemberAction.RESET_PASSWORD,
            ),
            availableActions(member(), currentUserId = 1),
        )
        assertTrue(
            MemberAction.JADIKAN_ANGGOTA in availableActions(member(role = Role.PENGURUS), 1)
        )
        assertEquals(
            listOf(MemberAction.AKTIFKAN, MemberAction.RESET_PASSWORD),
            availableActions(member(status = MemberStatus.NONAKTIF), 1),
        )
    }

    @Test
    fun `akun sendiri dan pendaftar tidak punya aksi`() {
        assertTrue(availableActions(member(role = Role.PENGURUS), currentUserId = 7).isEmpty())
        assertTrue(availableActions(member(status = MemberStatus.MENUNGGU), 1).isEmpty())
    }

    @Test
    fun `validasi form anggota`() {
        val valid = MemberInput("Budi", "20230140010", "b@b.co", "0812345678", "2023")
        assertEquals(emptyMap<String, String>(), valid.validate())
        assertEquals(
            emptyMap<String, String>(),
            valid.copy(nomorPunggung = "0", tinggi = "180").validate(),
        )
        assertEquals(
            setOf(MemberField.NOMOR_PUNGGUNG, MemberField.TINGGI),
            valid.copy(nomorPunggung = "100", tinggi = "0").validate().keys,
        )
        assertEquals(
            MemberField.ALL - setOf(
                MemberField.POSISI,
                MemberField.NOMOR_PUNGGUNG,
                MemberField.TINGGI,
            ),
            MemberInput().validate().keys,
        )
    }

    @Test
    fun `409 nomor punggung tampil di fieldnya`() {
        val pesan = "Nomor punggung sudah dipakai anggota aktif"
        assertEquals(
            mapOf(MemberField.NOMOR_PUNGGUNG to pesan),
            Resource.Error(pesan, 409).toFieldErrors(MemberField.ALL),
        )
    }

    @Test
    fun `inisial dan url foto`() {
        assertEquals("BS", inisial("budi  santoso putra"))
        assertEquals("A", inisial("Ani"))
        listOf("foto/a.png", "/uploads/foto/a.png", "uploads\\foto\\a.png").forEach {
            assertEquals("http://10.0.2.2:3000/uploads/foto/a.png", uploadUrl(it))
        }
    }

    private fun member(role: String = Role.ANGGOTA, status: String = MemberStatus.AKTIF) =
        MemberDto(
            id = 7,
            nama = "Budi",
            nim = "20230140010",
            email = "b@b.co",
            noHp = "0812345678",
            role = role,
            status = status,
            angkatan = 2023,
            posisi = null,
            nomorPunggung = null,
            tinggiCm = null,
            fotoPath = null,
            harusGantiPassword = false,
            createdAt = null,
        )
}
