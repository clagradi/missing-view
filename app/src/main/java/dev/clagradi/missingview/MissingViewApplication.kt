package dev.clagradi.missingview

import android.app.Application
import com.pico.spatial.ui.foundation.dsl.launch

class MissingViewApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        launch(::mainApp)
    }
}
