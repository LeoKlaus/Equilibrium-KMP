package me.wehrfritz.equilibrium

class MacOSPlatform : Platform {
    override val name: String = "macOS " + appleOsVersionString()
}

actual fun getPlatform(): Platform = MacOSPlatform()
