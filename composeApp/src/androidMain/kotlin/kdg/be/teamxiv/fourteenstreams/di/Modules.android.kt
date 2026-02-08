package kdg.be.teamxiv.fourteenstreams.di

import kdg.be.teamxiv.fourteenstreams.diTest.DiTestClass
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

actual val platformModule = module{
    singleOf(::DiTestClass)
}