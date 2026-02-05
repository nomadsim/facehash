package im.nmds.facehash.demoapp

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
