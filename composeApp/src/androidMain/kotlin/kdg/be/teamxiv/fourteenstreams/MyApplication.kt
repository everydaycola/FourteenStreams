package kdg.be.teamxiv.fourteenstreams

import android.app.Application
import kdg.be.teamxiv.fourteenstreams.data.di.initKoin
import org.koin.android.ext.koin.androidContext

class MyApplication: Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin{
            androidContext(this@MyApplication)
        }
    }
}