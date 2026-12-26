package com.zaknis.courthub

import com.zaknis.courthub.data.remote.dto.UserDto
import com.zaknis.courthub.ui.screen.profil.ProfilField
import com.zaknis.courthub.ui.screen.profil.ProfilUiState
import com.zaknis.courthub.util.buildFotoUrl
import com.zaknis.courthub.util.sampleSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfilTest {

    @Test
    fun `url foto memakai host server tanpa path api`() {
        assertEquals(
            "http://192.168.1.5:3000/uploads/profiles/a.jpg?v=9",
            buildFotoUrl("http://192.168.1.5:3000/api/", "/uploads/profiles/a.jpg", 9),
        )
        assertNull(buildFotoUrl("http://192.168.1.5:3000/api/", null, 9))
        assertNull(buildFotoUrl("bukan alamat", "/uploads/profiles/a.jpg", 9))
    }

    @Test
    fun `simpan aktif hanya kalau ada perubahan yang valid`() {
        val awal = state(tinggi = null)
        assertFalse(awal.bisaSimpan)
        assertTrue(awal.copy(noHp = "081234567890").bisaSimpan)
        assertTrue(awal.copy(tinggi = "250").bisaSimpan)
        assertFalse(awal.copy(tinggi = "250", isFotoDiproses = true).bisaSimpan)

        val salah = awal.copy(noHp = "0812", tinggi = "251")
        assertFalse(salah.bisaSimpan)
        assertEquals(ProfilField.ALL, salah.fieldErrors.keys)
    }

    @Test
    fun `tinggi lama di luar batas tidak menghalangi perubahan no hp`() {
        val awal = state(tinggi = 300)
        assertTrue(awal.copy(noHp = "081234567890").bisaSimpan)
        assertFalse(awal.copy(tinggi = "").bisaSimpan)
    }

    @Test
    fun `decode tidak lebih kecil dari ukuran target`() {
        assertEquals(1, sampleSize(1080, 1080))
        assertEquals(1, sampleSize(2159, 1080))
        assertEquals(2, sampleSize(4000, 1080))
        assertEquals(4, sampleSize(8000, 1080))
    }

    private fun state(tinggi: Int?) = ProfilUiState(
        user = UserDto(
            id = 7,
            nama = "Budi",
            email = "b@b.co",
            role = "ANGGOTA",
            status = "AKTIF",
            harusGantiPassword = false,
            fotoUrl = null,
            nim = "20230140010",
            noHp = "0812345678",
            angkatan = 2023,
            posisi = null,
            nomorPunggung = null,
            tinggiCm = tinggi,
        ),
        noHp = "0812345678",
        tinggi = tinggi?.toString().orEmpty(),
    )
}
