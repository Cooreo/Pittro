package app.pitto

import android.app.Application
import android.content.Context
import app.pitto.data.ApiFactory
import app.pitto.data.CacheStore
import app.pitto.data.PittoRepository
import app.pitto.data.SettingsRepository
import app.pitto.notif.Notifications

/** Prosty kontener zależności – bez frameworków DI. */
class AppContainer(context: Context) {
    val settingsRepository = SettingsRepository(context)
    val cacheStore = CacheStore(context)
    private val api = ApiFactory.createApi()
    val repository = PittoRepository(api = api, cache = cacheStore)
}

class PittoApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        Notifications.ensureChannel(this)
    }
}
