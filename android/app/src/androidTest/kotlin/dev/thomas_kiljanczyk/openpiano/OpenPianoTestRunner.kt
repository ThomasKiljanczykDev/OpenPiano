package dev.thomas_kiljanczyk.openpiano

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner

class OpenPianoTestRunner : AndroidJUnitRunner() {
    override fun newApplication(cl: ClassLoader?, className: String?, context: Context?): Application =
        super.newApplication(cl, OpenPianoTestApplication::class.java.name, context)
}
