package com.qrvault.util

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.annotation.StringRes
import com.qrvault.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/*
 * Smart Launch: "Pay" opens the linked banking app so the user can scan a merchant's QR there.
 *
 * It only ever OPENS the bank app (its scanner when a verified mechanism exists, otherwise its normal
 * launcher screen). It never starts, confirms or automates a payment, never reads anything from the
 * bank app, and never stores credentials.
 */

/**
 * A publicly documented way to open a bank app's QR scanner (official deep link / URI scheme).
 *
 * Only add one of these for a bank when the bank itself documents it, and record where in
 * [verifiedSource]. Never guess a scheme, an Activity name or extras.
 */
data class DirectScannerLaunch(
    val uri: String,
    val verifiedSource: String,
) {
    fun toIntent(packageName: String): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse(uri)).setPackage(packageName)
}

/**
 * How Pay behaves for one app. [directScanner] == null means launcher fallback only.
 * [fallbackHintRes] / [fallbackToastRes] tell the user where the scanner is inside that app.
 */
data class BankLaunchStrategy(
    val bank: BankApp,
    val directScanner: DirectScannerLaunch? = null,
    @StringRes val fallbackHintRes: Int = R.string.pay_hint_fallback,
    @StringRes val fallbackToastRes: Int = R.string.pay_toast_fallback,
) {
    val supportsDirectScanner: Boolean get() = directScanner != null
}

/**
 * Per-bank strategy registry.
 *
 * Verification status (research done 2026-10-31 against each bank's public help pages, Google Play
 * listing and developer documentation; no real-device testing of any bank app):
 *
 * | Bank              | Direct scanner | Notes                                                       |
 * |-------------------|----------------|-------------------------------------------------------------|
 * | Maybank / MAE     | NOT VERIFIED   | In-app QR scan exists; no documented external launch.       |
 * | CIMB OCTO         | NOT VERIFIED   | In-app DuitNow QR scan exists; no documented external launch.|
 * | RHB               | NOT VERIFIED   | No documented external launch found.                        |
 * | Public Bank/MyPB  | NOT VERIFIED   | "Scan (QR)" is an in-app feature only (bank FAQ).           |
 * | Hong Leong        | NOT VERIFIED   | DuitNow QR scan is in-app only; no documented launch.       |
 * | AmBank            | NOT VERIFIED   | No documented external launch found.                        |
 * | BSN               | NOT VERIFIED   | No documented external launch found.                        |
 * | Touch 'n Go eWallet | NOT VERIFIED | Help Centre: tap Scan on the home screen; no external link. |
 * |                   |                | Adyen's docs only describe a checkout redirect, not a scanner.|
 * | PayPal            | NOT VERIFIED   | Help article HELP1113: QR icon at top right of the app; no  |
 * |                   |                | deep link or URL scheme for it is documented.               |
 *
 * Package ids (checked against the Google Play listings, 2026-10-31): TNG eWallet
 * `my.com.tngdigital.ewallet` (TNG Digital Sdn Bhd); PayPal `com.paypal.android.p2pmobile` (PayPal Mobile).
 *
 * PayPal specifics: its scanner reads PayPal QR codes (pay a person or a PayPal seller), and a
 * "Seller QR code" is for RECEIVING payments in the regions PayPal lists (Malaysia is not among them).
 * It is not documented as a general-purpose or DuitNow scanner, so Pay for PayPal is a plain launch
 * with guidance and makes no claim about what the scanner will accept.
 *
 * An in-app scanner is NOT evidence that an external app may open it, so every bank is launcher
 * fallback only. To enable direct launch later, add an entry to [verified] with the bank's official
 * source, then test it on a device with that bank app installed.
 */
object BankLaunchStrategies {

    private val verified: Map<BankApp, DirectScannerLaunch> = emptyMap()

    fun forBank(bank: BankApp): BankLaunchStrategy {
        val direct = verified[bank]
        return when (bank) {
            BankApp.TNG_EWALLET -> BankLaunchStrategy(
                bank, direct, R.string.pay_hint_tng, R.string.pay_toast_tng,
            )
            BankApp.PAYPAL -> BankLaunchStrategy(
                bank, direct, R.string.pay_hint_paypal, R.string.pay_toast_paypal,
            )
            else -> BankLaunchStrategy(bank, direct)
        }
    }
}

/** Install state of a bank app, as reported by the platform. */
enum class BankInstallState { NOT_INSTALLED, DISABLED, INSTALLED }

/** The Android framework calls Smart Launch needs, so the logic can be unit-tested with a fake. */
interface BankLaunchEnvironment {
    fun installState(packageName: String): BankInstallState

    /** Normally `packageManager.getLaunchIntentForPackage`. */
    fun launchIntentFor(packageName: String): Intent?

    /** Starts [intent]. May throw [ActivityNotFoundException] or [SecurityException]. */
    fun start(intent: Intent)
}

sealed interface SmartLaunchResult {
    /** A verified direct scanner entry point was opened. */
    data class ScannerOpened(val bank: BankApp) : SmartLaunchResult

    /** The bank's normal launcher screen was opened; the user must find Scan QR themselves. */
    data class Fallback(val bank: BankApp, val directFailed: Boolean) : SmartLaunchResult

    data class NotInstalled(val bank: BankApp) : SmartLaunchResult

    /** Installed but disabled, or without a launchable entry point. */
    data class Unavailable(val bank: BankApp) : SmartLaunchResult

    data class Failed(val bank: BankApp) : SmartLaunchResult

    /** NONE / OTHER: no known bank app to open. Nothing is launched. */
    data object NoBankLinked : SmartLaunchResult
}

class SmartBankLauncher(
    private val environment: BankLaunchEnvironment,
    private val strategyFor: (BankApp) -> BankLaunchStrategy = BankLaunchStrategies::forBank,
) {

    fun launch(bank: BankApp): SmartLaunchResult {
        val pkg = bank.packageName ?: return SmartLaunchResult.NoBankLinked

        when (environment.installState(pkg)) {
            BankInstallState.NOT_INSTALLED -> return SmartLaunchResult.NotInstalled(bank)
            BankInstallState.DISABLED -> return SmartLaunchResult.Unavailable(bank)
            BankInstallState.INSTALLED -> Unit
        }

        val direct = strategyFor(bank).directScanner
        if (direct != null && tryStart(direct.toIntent(pkg))) {
            return SmartLaunchResult.ScannerOpened(bank)
        }

        // Reuses the existing launcher resolution rather than duplicating it.
        return when (val fallback = BankAppLauncher.prepare(bank, environment::launchIntentFor)) {
            is BankLaunchResult.Ready ->
                if (tryStart(fallback.intent)) {
                    SmartLaunchResult.Fallback(bank, directFailed = direct != null)
                } else {
                    SmartLaunchResult.Failed(bank)
                }
            BankLaunchResult.NotInstalled -> SmartLaunchResult.Unavailable(bank)
            BankLaunchResult.Unsupported -> SmartLaunchResult.NoBankLinked
        }
    }

    private fun tryStart(intent: Intent): Boolean = try {
        environment.start(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }
}

/** Single-flight guard: blocks repeated taps while a launch attempt is active. */
class LaunchGate {
    private val _active = MutableStateFlow(false)
    val active: StateFlow<Boolean> = _active

    /** Returns true if the caller got the gate; false if a launch is already active. */
    fun tryEnter(): Boolean = _active.compareAndSet(expect = false, update = true)

    fun exit() {
        _active.value = false
    }
}
