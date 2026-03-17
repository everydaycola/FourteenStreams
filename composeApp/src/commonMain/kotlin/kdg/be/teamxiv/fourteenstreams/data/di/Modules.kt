package kdg.be.teamxiv.fourteenstreams.data.di

import kdg.be.teamxiv.fourteenstreams.data.dataStore.SettingsRepository
import kdg.be.teamxiv.fourteenstreams.manager.NotificationManager
import kdg.be.teamxiv.fourteenstreams.ui.viewmodels.MainViewModel
import kdg.be.teamxiv.fourteenstreams.ui.viewmodels.OverlayViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

/**
 * An expected Koin [Module] that must be implemented by each platform (Android, iOS).
 * It contains target-specific dependencies that cannot be shared, such as platform-specific
 * managers or context-dependent classes.
 */
expect val platformModule: Module

/**
 * A shared Koin [Module] containing dependencies that are common across all platforms.
 * This includes repositories, view models, and platform-agnostic managers.
 */
val sharedModule = module {
    singleOf(::SettingsRepository)
    singleOf(::NotificationManager)
    viewModel { MainViewModel(get(), get(), get(), get(), get(), get(),get(),get()) }
    viewModel { OverlayViewModel(get(), get(), get()) }
}