package com.zaknis.courthub

import com.zaknis.courthub.util.Validators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ValidatorsTest {

    @Test
    fun `nilai valid diterima`() {
        assertNull(Validators.nama("Budi"))
        assertNull(Validators.nim("20230140010"))
        assertNull(Validators.email(" budi@umy.ac.id "))
        assertNull(Validators.noHp("0812345678"))
        assertNull(Validators.noHp("081234567890123"))
        assertNull(Validators.angkatan("2023"))
        assertNull(Validators.password("12345678"))
        assertNull(Validators.konfirmasi("12345678", "12345678"))
    }

    @Test
    fun `nilai tidak valid ditolak`() {
        listOf("", "2023014001", "202301400100", "2023014001a").forEach {
            assertNotNull(it, Validators.nim(it))
        }
        listOf("", "budi", "budi@umy", "bu di@umy.id").forEach {
            assertNotNull(it, Validators.email(it))
        }
        listOf("081234567", "0812345678901234", "+6281234567").forEach {
            assertNotNull(it, Validators.noHp(it))
        }
        assertNotNull(Validators.nama("   "))
        assertNotNull(Validators.angkatan("23"))
        assertEquals("Password minimal 8 karakter", Validators.password("1234567"))
        assertNotNull(Validators.konfirmasi("12345678", "12345679"))
    }
}
