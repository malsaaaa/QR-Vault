package com.qrvault.ui.components

import androidx.test.core.app.ApplicationProvider
import com.qrvault.R
import com.qrvault.util.BankApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BankLogosTest {

    private val brandedApps = BankApp.entries.filter { it != BankApp.NONE && it != BankApp.OTHER }

    @Test
    fun `all nine supported apps have a logo name`() {
        assertEquals(9, brandedApps.size)
        brandedApps.forEach { assertTrue("${it.key} needs a logo name", BankLogos.resourceName(it) != null) }
    }

    @Test
    fun `logo names are unique and follow the drawable naming convention`() {
        val names = brandedApps.mapNotNull { BankLogos.resourceName(it) }
        assertEquals(names.size, names.toSet().size)
        names.forEach { assertTrue(it, Regex("bank_logo_[a-z0-9_]+").matches(it)) }
    }

    @Test
    fun `NONE and OTHER have no logo and use the fallback`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        listOf(BankApp.NONE, BankApp.OTHER).forEach {
            assertNull(BankLogos.resourceName(it))
            assertNull(BankLogos.drawableFor(context, it))
        }
    }

    /**
     * Unit tests here run without app resources, so BankLogos.drawableFor() cannot see drawables.
     * Instead this checks the generated R class: each mapped name must be a real drawable, and the
     * explicit R.drawable references below fail to compile if a logo file is missing.
     */
    @Test
    fun `every supported app maps to a bundled logo drawable`() {
        val bundled = mapOf(
            BankApp.MAYBANK to R.drawable.bank_logo_maybank,
            BankApp.CIMB to R.drawable.bank_logo_cimb,
            BankApp.RHB to R.drawable.bank_logo_rhb,
            BankApp.PUBLIC_BANK to R.drawable.bank_logo_public_bank,
            BankApp.HONG_LEONG to R.drawable.bank_logo_hong_leong,
            BankApp.AMBANK to R.drawable.bank_logo_ambank,
            BankApp.BSN to R.drawable.bank_logo_bsn,
            BankApp.TNG_EWALLET to R.drawable.bank_logo_tng_ewallet,
            BankApp.PAYPAL to R.drawable.bank_logo_paypal,
        )
        assertEquals(brandedApps.toSet(), bundled.keys)
        bundled.forEach { (bank, expectedId) ->
            val name = BankLogos.resourceName(bank)!!
            val actualId = R.drawable::class.java.getField(name).getInt(null)
            assertEquals("${bank.key} maps to the wrong drawable", expectedId, actualId)
        }
    }

    @Test
    fun `a logo that has not been bundled resolves to null, never to a bad id`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        brandedApps.forEach {
            val id = BankLogos.drawableFor(context, it)
            if (id != null) assertNotEquals(0, id)
        }
    }
}
