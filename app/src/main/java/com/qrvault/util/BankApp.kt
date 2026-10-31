package com.qrvault.util

import android.content.Intent

/**
 * Banking / e-wallet / payment apps a QR item can be associated with.
 *
 * [packageName] values were checked against the official Google Play listing
 * (play.google.com/store/apps/details?id=<package>). Entries without a package
 * are not launchable. [key] is what gets persisted, so never rename it.
 */
enum class BankApp(
    val key: String,
    val displayName: String,
    val packageName: String?,
) {
    NONE("NONE", "None", null),
    MAYBANK("MAYBANK", "Maybank / MAE", "com.maybank2u.life"),
    CIMB("CIMB", "CIMB OCTO", "com.cimb.cimbocto"),
    RHB("RHB", "RHB", "com.rhbgroup.rhbmobilebanking"),
    PUBLIC_BANK("PUBLIC_BANK", "Public Bank / MyPB", "com.pbb.mypb"),
    HONG_LEONG("HONG_LEONG", "Hong Leong", "my.com.hongleongconnect.mobileconnect"),
    AMBANK("AMBANK", "AmBank", "com.ambank.ambankonline"),
    BSN("BSN", "BSN", "com.bsn.mybsn"),
    TNG_EWALLET("TNG_EWALLET", "Touch 'n Go eWallet", "my.com.tngdigital.ewallet"),
    PAYPAL("PAYPAL", "PayPal", "com.paypal.android.p2pmobile"),
    OTHER("OTHER", "Other", null);

    val isLaunchable: Boolean get() = packageName != null

    /** Official Play Store listing for this app, if its package is known. */
    val playStoreUrl: String?
        get() = packageName?.let { "https://play.google.com/store/apps/details?id=$it" }

    companion object {
        /** Unknown or legacy keys fall back to [NONE]. */
        fun fromKey(key: String?): BankApp = entries.firstOrNull { it.key == key } ?: NONE
    }
}

sealed interface BankLaunchResult {
    data class Ready(val intent: Intent) : BankLaunchResult
    data object NotInstalled : BankLaunchResult
    data object Unsupported : BankLaunchResult
}

/** App launcher only: resolves the target's regular launcher intent, nothing more. */
object BankAppLauncher {

    /**
     * [launchIntentFor] is normally `packageManager::getLaunchIntentForPackage`;
     * it returns null when the package is missing or not launchable.
     */
    fun prepare(bank: BankApp, launchIntentFor: (String) -> Intent?): BankLaunchResult {
        val pkg = bank.packageName ?: return BankLaunchResult.Unsupported
        val intent = launchIntentFor(pkg) ?: return BankLaunchResult.NotInstalled
        return BankLaunchResult.Ready(intent)
    }
}
