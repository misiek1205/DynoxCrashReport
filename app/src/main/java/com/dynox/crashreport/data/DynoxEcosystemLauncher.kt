package com.dynox.crashreport.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Immutable

@Immutable
data class SisterApp(
    val packageId: String,
    val titlePl: String,
    val titleEn: String,
    val subtitlePl: String,
    val subtitleEn: String,
)

object DynoxEcosystemLauncher {
    const val DYNOX_PACKAGE = "com.michalk.elm327aiscanner"
    const val UFG_OC_CHECK_URL = "https://www.ufg.pl/infoportal/faces/oracle/webcenter/portalapp/pagehierarchy/Page190.jspx"

    val SISTER_APPS: List<SisterApp> = listOf(
        SisterApp(
            packageId = "com.dynox.dashguide",
            titlePl = "Dynox Kontrolki AI & OBD",
            titleEn = "Dynox AI Dash Lights & OBD",
            subtitlePl = "Skaner kontrolek AI i słownik kodów OBD offline",
            subtitleEn = "Offline AI warning light scanner & OBD codes",
        ),
        SisterApp(
            packageId = "com.dynox.wheelcalc",
            titlePl = "Dynox Opony, ET & Spalanie",
            titleEn = "Dynox Tires, ET & Fuel",
            subtitlePl = "Wizualizator felg AI, kalkulator ET, spalanie i LPG",
            subtitleEn = "AI rim visualizer, ET offset, fuel & LPG calculator",
        ),
        SisterApp(
            packageId = "com.dynox.servicebook",
            titlePl = "Dynox Dziennik Serwisowy",
            titleEn = "Dynox Service Book",
            subtitlePl = "Terminy, skaner paragonów AI i eksport PDF",
            subtitleEn = "Reminders, AI receipt scanner & PDF export",
        ),
        SisterApp(
            packageId = "com.dynox.level4x4",
            titlePl = "Dynox Poziomica 4x4 & Kamper",
            titleEn = "Dynox Level 4x4 & Camper",
            subtitlePl = "Kliny pod kampera, przechyłomierz 4×4 i G-Force",
            subtitleEn = "Camper ramps, 4×4 inclinometer & G-Force",
        ),
        SisterApp(
            packageId = "com.dynox.carimport",
            titlePl = "Dynox Import Auta & Umowa K/S",
            titleEn = "Dynox Car Import & Contract",
            subtitlePl = "Akcyza 2026, PCC-3 i umowa kupna-sprzedaży PDF",
            subtitleEn = "2026 import tax, PCC-3 & PDF sale contract",
        ),
    )

    fun isInstalled(context: Context, packageId: String): Boolean =
        runCatching { context.packageManager.getLaunchIntentForPackage(packageId) != null }.getOrDefault(false)

    fun openOrInstallApp(context: Context, packageId: String) {
        val launch = runCatching { context.packageManager.getLaunchIntentForPackage(packageId) }.getOrNull()
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(launch) }
            return
        }
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageId")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(market) }
    }

    fun dialEmergency(context: Context, number: String = "112") {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openUrl(context: Context, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
