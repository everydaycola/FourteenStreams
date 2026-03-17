plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    alias(libs.plugins.dokka)
    // for local.properties config
    id("com.codingfeline.buildkonfig") version "0.17.1" apply false
}

dependencies{
    dokka(projects.composeApp)
}

dokka {
    dokkaPublications.html {
        moduleName.set("Fourteenstreams")
        outputDirectory.set(layout.buildDirectory.dir("dokka/html"))
    }
}