package me.wehrfritz.equilibrium

import platform.UIKit.UIDevice

class IOSPlatform : Platform {
    override val name: String = UIDevice.currentDevice.systemName() + " " + appleOsVersionString()
}

actual fun getPlatform(): Platform = IOSPlatform()
