package io.github.perruzz.stacco

import android.app.Application
import android.content.Context
import android.os.LocaleList
import io.github.perruzz.stacco.data.StaccoRepository
import io.github.perruzz.stacco.domain.Engine
import io.github.perruzz.stacco.notify.AppSync
import io.github.perruzz.stacco.notify.BankAlertWorker
import io.github.perruzz.stacco.notify.Notifications
import io.github.perruzz.stacco.notify.UpdateWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class StaccoApp : Application() {

    /** Lives as long as the process: used for background sync work. */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var repository: StaccoRepository
        private set

    override fun onCreate() {
        super.onCreate()
        // In the order the phone has them: on one in German and then in English the default is English,
        // the one Stacco speaks there, but a week still begins on Monday.
        Engine.phone = { LocaleList.getDefault()[0] }
        repository = StaccoRepository.create(this, CoroutineScope(SupervisorJob() + Dispatchers.IO))
        Notifications.createChannels(this)
        AppSync.start(this, repository, appScope)
        BankAlertWorker.schedule(this)
        // The Google Play build is updated by the store: no daily look at GitHub (and none left
        // over from a GitHub install it replaced).
        if (BuildConfig.GITHUB_UPDATES) UpdateWorker.schedule(this) else UpdateWorker.cancel(this)
    }
}

val Context.stacco: StaccoApp get() = applicationContext as StaccoApp
