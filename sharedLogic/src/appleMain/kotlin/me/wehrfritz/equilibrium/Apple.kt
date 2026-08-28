package me.wehrfritz.equilibrium

import platform.Foundation.NSProcessInfo

/**
 * Code shared by every Apple target (iosArm64, iosSimulatorArm64, macosArm64).
 *
 * Available here: kotlin stdlib, everything from commonMain, and the C-interop
 * common to all Apple targets — platform.Foundation.*, platform.darwin.*,
 * platform.posix.*. NOT available: platform.UIKit.* (iOS/tvOS only) or
 * platform.AppKit.* (macOS only) — those stay in iosMain / macosMain.
 */
internal fun appleOsVersionString(): String =
    NSProcessInfo.processInfo.operatingSystemVersionString
