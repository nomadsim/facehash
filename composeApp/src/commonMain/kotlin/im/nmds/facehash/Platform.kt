package im.nmds.facehash

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform