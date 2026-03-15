package kdg.be.teamxiv.fourteenstreams.data.di

import kdg.be.teamxiv.fourteenstreams.data.dataStore.SettingsRepository
import kdg.be.teamxiv.fourteenstreams.manager.NotificationManager
import kdg.be.teamxiv.fourteenstreams.manager.StreamerManager
import kdg.be.teamxiv.fourteenstreams.ui.viewmodels.MainViewModel
import kdg.be.teamxiv.fourteenstreams.ui.viewmodels.OverlayViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

//In platform modules we find dependencies that change for each target.
//In my example the DiTestClass on IOS doesn't require a dependency. On android it depends on context (a verry android thing)
//Platform module allows us to define those for each platform themselves.
//Look in androidmain/diTest/DiTestClass.android.kt for more information.

expect val platformModule: Module

val sharedModule = module{
    singleOf(::SettingsRepository)
    singleOf(::NotificationManager)
    singleOf(::StreamerManager)
    viewModel { MainViewModel(get(), get(), get(), get(), get()) }
    viewModel { OverlayViewModel(get(), get(), get()) }
}