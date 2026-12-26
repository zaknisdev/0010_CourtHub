package com.zaknis.courthub

import com.zaknis.courthub.ui.screen.register.RegisterField
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.toFieldErrors
import org.junit.Assert.assertEquals
import org.junit.Test

class RegisterErrorTest {

    @Test
    fun `error 409 dipasangkan ke field NIM atau email`() {
        assertEquals(
            mapOf("nim" to "NIM sudah terdaftar"),
            Resource.Error("NIM sudah terdaftar", 409).toFieldErrors(RegisterField.ALL),
        )
        assertEquals(
            mapOf("email" to "Email sudah terdaftar"),
            Resource.Error("Email sudah terdaftar", 409).toFieldErrors(RegisterField.ALL),
        )
    }

    @Test
    fun `error lain tetap menjadi pesan umum`() {
        assertEquals(emptyMap<String, String>(), Resource.Error("Email rusak", 500).toFieldErrors(RegisterField.ALL))
        assertEquals(
            emptyMap<String, String>(),
            Resource.Error("Validasi gagal", 400, mapOf("lain" to "x")).toFieldErrors(RegisterField.ALL),
        )
    }
}
