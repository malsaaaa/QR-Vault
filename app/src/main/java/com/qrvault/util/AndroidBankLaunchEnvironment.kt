package com.qrvault.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

/**
 * Real [BankLaunchEnvironment]. Package visibility for the supported banks is declared in the
 * manifest `<queries>` block, so no broad package permission is needed.
 */
class AndroidBankLaunchEnvironment(context: Context) : BankLaunchEnvironment {

    private val appContext = context.applicationContext
    private val packageManager: PackageManager = appContext.packageManager

    override fun installState(packageName: String): BankInstallState = try {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            packageManager.getApplicationInfo(packageName, 0)
        }
        if (info.enabled) BankInstallState.INSTALLED else BankInstallState.DISABLED
    } catch (e: PackageManager.NameNotFoundException) {
        BankInstallState.NOT_INSTALLED
    }

    override fun launchIntentFor(packageName: String): Intent? =
        packageManager.getLaunchIntentForPackage(packageName)

    override fun start(intent: Intent) {
        appContext.startActivity(intent)
    }
}
