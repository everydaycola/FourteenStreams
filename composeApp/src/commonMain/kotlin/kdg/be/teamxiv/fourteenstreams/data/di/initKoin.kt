package kdg.be.teamxiv.fourteenstreams.data.di

import org.koin.core.context.startKoin
import org.koin.dsl.KoinAppDeclaration

/**
 * Initializes the Koin dependency injection framework.
 * This function is called during application startup to register both shared and platform-specific modules.
 *
 * @param config An optional [KoinAppDeclaration] used for platform-specific Koin configuration
 * (e.g., providing an Android Context).
 */
fun initKoin(config: KoinAppDeclaration? = null) {
    startKoin {
        config?.invoke(this)
        modules(sharedModule, platformModule)
    }
}