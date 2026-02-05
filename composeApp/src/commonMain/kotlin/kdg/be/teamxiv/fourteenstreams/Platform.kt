package kdg.be.teamxiv.fourteenstreams

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform