package com.qrvault.util

import android.content.ActivityNotFoundException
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
class SmartBankLaunchTest {

    private class FakeEnvironment(
        private val state: BankInstallState = BankInstallState.INSTALLED,
        private val hasLauncherIntent: Boolean = true,
        private val failing: (Intent) -> Throwable? = { null },
    ) : BankLaunchEnvironment {
        val started = mutableListOf<Intent>()
        val launcherLookups = mutableListOf<String>()
        var stateQueries = 0

        override fun installState(packageName: String): BankInstallState {
            stateQueries++
            return state
        }

        override fun launchIntentFor(packageName: String): Intent? {
            launcherLookups += packageName
            return if (hasLauncherIntent) {
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(packageName)
            } else {
                null
            }
        }

        override fun start(intent: Intent) {
            failing(intent)?.let { throw it }
            started += intent
        }
    }

    private val verifiedMaybank = DirectScannerLaunch(
        uri = "example-bank://scan",
        verifiedSource = "test fixture",
    )

    /** A strategy table where only Maybank has a (fictional, test-only) verified scanner. */
    private val onlyMaybankDirect: (BankApp) -> BankLaunchStrategy = { bank ->
        BankLaunchStrategy(bank, if (bank == BankApp.MAYBANK) verifiedMaybank else null)
    }

    private fun isDirect(intent: Intent) = intent.action == Intent.ACTION_VIEW

    // ---- Strategy classification --------------------------------------------------------

    @Test
    fun `no supported bank is classified as direct scanner until verified`() {
        BankApp.entries.forEach {
            val strategy = BankLaunchStrategies.forBank(it)
            assertEquals(it, strategy.bank)
            assertFalse("${it.key} must stay fallback-only until verified", strategy.supportsDirectScanner)
            assertNull(strategy.directScanner)
        }
    }

    @Test
    fun `strategy reports direct support only when a scanner mechanism is present`() {
        assertTrue(BankLaunchStrategy(BankApp.MAYBANK, verifiedMaybank).supportsDirectScanner)
        assertFalse(BankLaunchStrategy(BankApp.MAYBANK).supportsDirectScanner)
    }

    @Test
    fun `direct scanner intent targets the bank package only`() {
        val intent = verifiedMaybank.toIntent("com.maybank2u.life")
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals("example-bank://scan", intent.dataString)
        assertEquals("com.maybank2u.life", intent.`package`)
    }

    // ---- Fallback selection -------------------------------------------------------------

    @Test
    fun `every linked bank falls back to its launcher with the real strategy table`() {
        BankApp.entries.filter { it.isLaunchable }.forEach { bank ->
            val env = FakeEnvironment()
            val result = SmartBankLauncher(env).launch(bank)

            assertEquals(SmartLaunchResult.Fallback(bank, directFailed = false), result)
            assertEquals(1, env.started.size)
            assertEquals(bank.packageName, env.started.single().`package`)
            assertFalse(isDirect(env.started.single()))
        }
    }

    @Test
    fun `strategy selection is per bank`() {
        val maybankEnv = FakeEnvironment()
        val rhbEnv = FakeEnvironment()

        val maybank = SmartBankLauncher(maybankEnv, onlyMaybankDirect).launch(BankApp.MAYBANK)
        val rhb = SmartBankLauncher(rhbEnv, onlyMaybankDirect).launch(BankApp.RHB)

        assertEquals(SmartLaunchResult.ScannerOpened(BankApp.MAYBANK), maybank)
        assertEquals(SmartLaunchResult.Fallback(BankApp.RHB, directFailed = false), rhb)
        assertTrue(isDirect(maybankEnv.started.single()))
        assertFalse(isDirect(rhbEnv.started.single()))
    }

    @Test
    fun `TNG eWallet and PayPal use the same fallback flow with their own guidance`() {
        listOf(BankApp.TNG_EWALLET, BankApp.PAYPAL).forEach { app ->
            val env = FakeEnvironment()
            assertEquals(
                SmartLaunchResult.Fallback(app, directFailed = false),
                SmartBankLauncher(env).launch(app),
            )
            assertEquals(app.packageName, env.started.single().`package`)
            assertFalse(BankLaunchStrategies.forBank(app).supportsDirectScanner)
        }
        val generic = BankLaunchStrategies.forBank(BankApp.MAYBANK)
        val tng = BankLaunchStrategies.forBank(BankApp.TNG_EWALLET)
        val paypal = BankLaunchStrategies.forBank(BankApp.PAYPAL)
        assertEquals(com.qrvault.R.string.pay_hint_tng, tng.fallbackHintRes)
        assertEquals(com.qrvault.R.string.pay_hint_paypal, paypal.fallbackHintRes)
        assertEquals(com.qrvault.R.string.pay_hint_fallback, generic.fallbackHintRes)
        assertEquals(com.qrvault.R.string.pay_toast_fallback, generic.fallbackToastRes)
    }

    @Test
    fun `TNG eWallet and PayPal report not installed like any other app`() {
        listOf(BankApp.TNG_EWALLET, BankApp.PAYPAL).forEach { app ->
            val env = FakeEnvironment(state = BankInstallState.NOT_INSTALLED)
            assertEquals(SmartLaunchResult.NotInstalled(app), SmartBankLauncher(env).launch(app))
            assertTrue(env.started.isEmpty())
            assertEquals(
                "https://play.google.com/store/apps/details?id=${app.packageName}",
                app.playStoreUrl,
            )
        }
    }

    // ---- Direct launch and its failure ----------------------------------------------------

    @Test
    fun `successful direct launch does not touch the launcher fallback`() {
        val env = FakeEnvironment()
        val result = SmartBankLauncher(env, onlyMaybankDirect).launch(BankApp.MAYBANK)

        assertEquals(SmartLaunchResult.ScannerOpened(BankApp.MAYBANK), result)
        assertEquals(1, env.started.size)
        assertTrue(env.launcherLookups.isEmpty())
    }

    @Test
    fun `direct launch ActivityNotFound falls back to the launcher`() {
        val env = FakeEnvironment(failing = { if (isDirect(it)) ActivityNotFoundException() else null })
        val result = SmartBankLauncher(env, onlyMaybankDirect).launch(BankApp.MAYBANK)

        assertEquals(SmartLaunchResult.Fallback(BankApp.MAYBANK, directFailed = true), result)
        assertEquals(1, env.started.size)
        assertFalse(isDirect(env.started.single()))
    }

    @Test
    fun `direct launch SecurityException falls back to the launcher`() {
        val env = FakeEnvironment(failing = { if (isDirect(it)) SecurityException("blocked") else null })
        val result = SmartBankLauncher(env, onlyMaybankDirect).launch(BankApp.MAYBANK)

        assertEquals(SmartLaunchResult.Fallback(BankApp.MAYBANK, directFailed = true), result)
    }

    @Test
    fun `fallback launch failure is reported without crashing`() {
        val notFound = FakeEnvironment(failing = { ActivityNotFoundException() })
        val denied = FakeEnvironment(failing = { SecurityException("denied") })

        assertEquals(
            SmartLaunchResult.Failed(BankApp.CIMB),
            SmartBankLauncher(notFound).launch(BankApp.CIMB),
        )
        assertEquals(
            SmartLaunchResult.Failed(BankApp.CIMB),
            SmartBankLauncher(denied).launch(BankApp.CIMB),
        )
        assertTrue(notFound.started.isEmpty())
    }

    @Test
    fun `direct and fallback both failing ends in Failed`() {
        val env = FakeEnvironment(failing = { ActivityNotFoundException() })
        val result = SmartBankLauncher(env, onlyMaybankDirect).launch(BankApp.MAYBANK)
        assertEquals(SmartLaunchResult.Failed(BankApp.MAYBANK), result)
    }

    // ---- Missing / unavailable apps -------------------------------------------------------

    @Test
    fun `not installed bank is reported and nothing is launched`() {
        val env = FakeEnvironment(state = BankInstallState.NOT_INSTALLED)
        val result = SmartBankLauncher(env, onlyMaybankDirect).launch(BankApp.MAYBANK)

        assertEquals(SmartLaunchResult.NotInstalled(BankApp.MAYBANK), result)
        assertTrue(env.started.isEmpty())
        assertTrue(env.launcherLookups.isEmpty())
    }

    @Test
    fun `not installed result exposes the verified Play Store link`() {
        val result = SmartBankLauncher(FakeEnvironment(state = BankInstallState.NOT_INSTALLED))
            .launch(BankApp.BSN) as SmartLaunchResult.NotInstalled
        assertEquals("https://play.google.com/store/apps/details?id=com.bsn.mybsn", result.bank.playStoreUrl)
    }

    @Test
    fun `disabled bank is unavailable and nothing is launched`() {
        val env = FakeEnvironment(state = BankInstallState.DISABLED)
        val result = SmartBankLauncher(env).launch(BankApp.AMBANK)

        assertEquals(SmartLaunchResult.Unavailable(BankApp.AMBANK), result)
        assertTrue(env.started.isEmpty())
    }

    @Test
    fun `installed bank without a launcher entry is unavailable`() {
        val env = FakeEnvironment(hasLauncherIntent = false)
        val result = SmartBankLauncher(env).launch(BankApp.HONG_LEONG)

        assertEquals(SmartLaunchResult.Unavailable(BankApp.HONG_LEONG), result)
        assertTrue(env.started.isEmpty())
    }

    // ---- Invalid / missing bank association -------------------------------------------------

    @Test
    fun `NONE and OTHER never launch anything`() {
        listOf(BankApp.NONE, BankApp.OTHER).forEach {
            val env = FakeEnvironment()
            assertEquals(SmartLaunchResult.NoBankLinked, SmartBankLauncher(env).launch(it))
            assertEquals(0, env.stateQueries)
            assertTrue(env.started.isEmpty())
            assertTrue(env.launcherLookups.isEmpty())
        }
    }

    @Test
    fun `unknown stored bank key resolves to no bank linked`() {
        val env = FakeEnvironment()
        val bank = BankApp.fromKey("REMOVED_BANK")
        assertEquals(SmartLaunchResult.NoBankLinked, SmartBankLauncher(env).launch(bank))
        assertTrue(env.started.isEmpty())
    }

    @Test
    fun `result keeps the exact bank that was requested`() {
        BankApp.entries.filter { it.isLaunchable }.forEach { bank ->
            val result = SmartBankLauncher(FakeEnvironment()).launch(bank) as SmartLaunchResult.Fallback
            assertSame(bank, result.bank)
        }
    }

    // ---- Duplicate launch prevention --------------------------------------------------------

    @Test
    fun `launch gate admits one launch at a time`() {
        val gate = LaunchGate()
        assertFalse(gate.active.value)

        assertTrue(gate.tryEnter())
        assertTrue(gate.active.value)
        assertFalse("second tap while active must be ignored", gate.tryEnter())

        gate.exit()
        assertFalse(gate.active.value)
        assertTrue(gate.tryEnter())
    }
}
