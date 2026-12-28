package com.dynox.crashreport

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import com.dynox.crashreport.data.DataStoreCrashReportPreferences
import com.dynox.crashreport.data.DynoxEcosystemLauncher
import com.dynox.crashreport.data.MlKitDocumentOcrEngine
import com.dynox.crashreport.ui.CrashReportApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val prefs = remember { DataStoreCrashReportPreferences(applicationContext) }
            val ocrEngine = remember { MlKitDocumentOcrEngine(applicationContext) }
            val isDynoxInstalled = remember {
                DynoxEcosystemLauncher.isInstalled(applicationContext, DynoxEcosystemLauncher.DYNOX_PACKAGE)
            }
            CrashReportApp(
                preferences = prefs,
                ocrEngine = ocrEngine,
                isDynoxInstalled = isDynoxInstalled,
                onOpenDynox = {
                    DynoxEcosystemLauncher.openOrInstallApp(
                        applicationContext,
                        DynoxEcosystemLauncher.DYNOX_PACKAGE,
                    )
                },
            )
        }
    }
}
