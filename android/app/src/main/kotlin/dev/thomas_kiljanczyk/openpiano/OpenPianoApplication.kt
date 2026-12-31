package dev.thomas_kiljanczyk.openpiano

import android.app.Application
import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.StrictMode
import android.provider.Settings
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import dev.thomas_kiljanczyk.openpiano.core.common.allowingThreadDiskReads
import dev.thomas_kiljanczyk.openpiano.di.AppGraph
import dev.thomas_kiljanczyk.openpiano.di.OpenPianoGraph
import dev.zacsweers.metro.createGraphFactory

open class OpenPianoApplication : Application() {

    open val graph: OpenPianoGraph by lazy { createGraphFactory<AppGraph.Factory>().create(this) }

    override fun onCreate() {
        super.onCreate()

        val isDebuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

        if (isDebuggable) {
            setupStrictMode()
        }

        // Excludes Firebase Test Lab / pre-launch report runs from analytics.
        val isRunningInFirebaseTestLab = allowingThreadDiskReads {
            Settings.System.getString(contentResolver, "firebase.test.lab") == "true"
        }
        graph.analyticsHelper.setCollectionEnabled(!isDebuggable && !isRunningInFirebaseTestLab)

        graph.localeManager.applyLocaleOnStartup()
        graph.themeManager.applyThemeOnStartup()

        // Process-scoped, not per-activity: a finishing activity's onStop can land after its
        // replacement's onStart and would stop the stream under the visible one.
        val audioEngine = graph.audioEngine
        val midiOutput = graph.midiOutputCoordinator
        midiOutput.start()
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStart(owner: LifecycleOwner) {
                    audioEngine.start()
                    midiOutput.setForeground(true)
                }

                override fun onStop(owner: LifecycleOwner) {
                    audioEngine.stop()
                    midiOutput.setForeground(false)
                }
            },
        )
    }

    private fun setupStrictMode() {
        val threadPolicyBuilder = StrictMode.ThreadPolicy.Builder().detectAll()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            threadPolicyBuilder.permitExplicitGc()
        }
        StrictMode.setThreadPolicy(
            threadPolicyBuilder.penaltyLog().build(),
        )

        StrictMode.setVmPolicy(
            StrictMode.VmPolicy.Builder().detectAll().penaltyLog().build(),
        )
    }
}
