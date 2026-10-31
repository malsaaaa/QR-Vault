package com.qrvault.util

import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BankAppTest {

    @Test
    fun `fromKey round-trips every bank`() {
        BankApp.entries.forEach { assertEquals(it, BankApp.fromKey(it.key)) }
    }

    @Test
    fun `unknown or null key falls back to NONE`() {
        assertEquals(BankApp.NONE, BankApp.fromKey("SOME_REMOVED_BANK"))
        assertEquals(BankApp.NONE, BankApp.fromKey(null))
        assertEquals(BankApp.NONE, BankApp.fromKey(""))
    }

    @Test
    fun `NONE and OTHER are not launchable and have no store link`() {
        listOf(BankApp.NONE, BankApp.OTHER).forEach {
            assertFalse(it.isLaunchable)
            assertNull(it.playStoreUrl)
        }
    }

    @Test
    fun `every launchable bank has a unique package and an official Play URL`() {
        val launchable = BankApp.entries.filter { it.isLaunchable }
        assertEquals(launchable.size, launchable.mapNotNull { it.packageName }.toSet().size)
        launchable.forEach {
            assertEquals(
                "https://play.google.com/store/apps/details?id=${it.packageName}",
                it.playStoreUrl,
            )
        }
    }

    @Test
    fun `TNG eWallet and PayPal are selectable with their verified packages`() {
        assertEquals("my.com.tngdigital.ewallet", BankApp.TNG_EWALLET.packageName)
        assertEquals("com.paypal.android.p2pmobile", BankApp.PAYPAL.packageName)
        assertEquals("Touch 'n Go eWallet", BankApp.TNG_EWALLET.displayName)
        assertEquals("PayPal", BankApp.PAYPAL.displayName)
        assertTrue(BankApp.TNG_EWALLET.isLaunchable && BankApp.PAYPAL.isLaunchable)
        assertEquals(BankApp.TNG_EWALLET, BankApp.fromKey("TNG_EWALLET"))
        assertEquals(BankApp.PAYPAL, BankApp.fromKey("PAYPAL"))
    }

    @Test
    fun `existing persisted keys are unchanged`() {
        listOf("NONE", "MAYBANK", "CIMB", "RHB", "PUBLIC_BANK", "HONG_LEONG", "AMBANK", "BSN", "OTHER")
            .forEach { assertEquals(it, BankApp.fromKey(it).key) }
    }

    @Test
    fun `unsupported bank never queries the package manager`() {
        var queried = false
        val result = BankAppLauncher.prepare(BankApp.OTHER) { queried = true; null }
        assertEquals(BankLaunchResult.Unsupported, result)
        assertFalse(queried)
        assertEquals(BankLaunchResult.Unsupported, BankAppLauncher.prepare(BankApp.NONE) { null })
    }

    @Test
    fun `installed bank yields its launch intent`() {
        val intent = Intent(Intent.ACTION_MAIN).setPackage("com.maybank2u.life")
        var requested: String? = null
        val result = BankAppLauncher.prepare(BankApp.MAYBANK) { requested = it; intent }

        assertEquals("com.maybank2u.life", requested)
        assertTrue(result is BankLaunchResult.Ready)
        assertSame(intent, (result as BankLaunchResult.Ready).intent)
    }

    @Test
    fun `null launch intent means not installed`() {
        assertEquals(BankLaunchResult.NotInstalled, BankAppLauncher.prepare(BankApp.RHB) { null })
    }

    @Test
    fun `real package manager reports an absent banking app as not installed`() {
        val pm = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>().packageManager
        val result = BankAppLauncher.prepare(BankApp.BSN, pm::getLaunchIntentForPackage)
        assertEquals(BankLaunchResult.NotInstalled, result)
    }
}
