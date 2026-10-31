package com.qrvault.ui.components

import androidx.test.core.app.ApplicationProvider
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

    @Test
    fun `every supported app has its logo bundled`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        brandedApps.forEach {
            val id = BankLogos.drawableFor(context, it)
            assertTrue("missing logo drawable for ${it.key}", id != null && id != 0)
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
