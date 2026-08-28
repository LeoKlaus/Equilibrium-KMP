package me.wehrfritz.equilibrium

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform