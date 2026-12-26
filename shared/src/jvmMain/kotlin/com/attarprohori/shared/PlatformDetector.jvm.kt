package com.attarprohori.shared

actual fun currentTargetPlatform(): TargetPlatform {
    val vmName = System.getProperty("java.vm.name").orEmpty().lowercase()
    val osName = System.getProperty("os.name").orEmpty().lowercase()
    val vendor = System.getProperty("java.vendor").orEmpty().lowercase()
    return when {
        "dalvik" in vmName || "art" in vmName || "android" in vendor -> TargetPlatform.ANDROID
        "win" in osName -> TargetPlatform.WINDOWS
        "mac" in osName || "darwin" in osName -> TargetPlatform.MACOS
        else -> TargetPlatform.LINUX
    }
}
