package kdg.be.teamxiv.fourteenstreams.di

import kdg.be.teamxiv.fourteenstreams.diTest.DiTestClass
import kdg.be.teamxiv.fourteenstreams.manager.Streamer
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

actual val platformModule = module{
    singleOf(::DiTestClass)
    //For testing purposes
    viewModelOf(::Streamer)
}