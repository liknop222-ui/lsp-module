// Top-level build file for HookGuard LSPosed Module
plugins {
    id("com.android.application") version "8.2.0" apply false
}

// 统一版本管理
ext {
    set("minSdkVersion", 26)
    set("targetSdkVersion", 34)
    set("compileSdkVersion", 34)
    set("versionCode", 1)
    set("versionName", "1.0.0")
}

// 清理任务
tasks.register<Delete>("clean") {
    delete(rootProject.layout.buildDirectory)
}
