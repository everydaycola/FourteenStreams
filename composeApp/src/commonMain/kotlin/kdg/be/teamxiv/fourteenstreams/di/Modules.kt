package kdg.be.teamxiv.fourteenstreams.di

import dev.icerock.moko.permissions.PermissionsController
import kdg.be.teamxiv.fourteenstreams.dataStore.SettingsRepository
import kdg.be.teamxiv.fourteenstreams.ui.viewmodels.MainViewModel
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
    singleOf(::PermissionsController)
    singleOf(::SettingsRepository)
    viewModel { MainViewModel(get(), get()) }
}