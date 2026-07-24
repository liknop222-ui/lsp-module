plugins {
    id("com.android.application")
}

android {
    namespace = "com.hookguard.module"
    compileSdk = rootProject.ext.get("compileSdkVersion") as Int

    defaultConfig {
        applicationId = "com.hookguard.module"
        minSdk = rootProject.ext.get("minSdkVersion") as Int
        targetSdk = rootProject.ext.get("targetSdkVersion") as Int
        versionCode = rootProject.ext.get("versionCode") as Int
        versionName = rootProject.ext.get("versionName") as String

        // 仅编译需要的 ABI（减小 APK 体积）
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
        }
    }

    // 签名配置（发布时需要提供 keystore）
    // 通过 gradle.properties 或 -P 参数传入：
    //   KEYSTORE_PATH, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD
    signingConfigs {
        create("release") {
            val ksPath = project.findProperty("KEYSTORE_PATH") as? String
            if (ksPath != null) {
                storeFile = file(ksPath)
                storePassword = (project.findProperty("KEYSTORE_PASSWORD") as? String) ?: ""
                keyAlias = (project.findProperty("KEY_ALIAS") as? String) ?: ""
                keyPassword = (project.findProperty("KEY_PASSWORD") as? String) ?: ""
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true

            // 签名配置
            val hasSigningConfig = project.findProperty("KEYSTORE_PATH") != null
            if (hasSigningConfig) {
                signingConfig = signingConfigs.getByName("release")
            }

            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )

            // 构建配置字段
            buildConfigField("boolean", "ENABLE_LOGGING", "false")
        }

        debug {
            isMinifyEnabled = false
            isDebuggable = true

            // Debug 版也启用 R8 但保留调试信息
            isShrinkResources = false

            buildConfigField("boolean", "ENABLE_LOGGING", "true")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    // 禁用不必要的资源
    packaging {
        resources {
            excludes += listOf(
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE",
                "META-INF/NOTICE",
                "META-INF/*.kotlin_module"
            )
        }
    }

    // 构建特性
    buildFeatures {
        buildConfig = true
    }

    // Lint 配置
    lint {
        disable += setOf("MissingTranslation", "ExtraTranslation")
        abortOnError = false
    }
}

// 离线模式跳过 lint (需要下载 lint-gradle 依赖)
tasks.configureEach {
    if (name.contains("lintVital")) {
        enabled = false
    }
}

dependencies {
    // Xposed/LSPosed API (仅编译时需要)
    compileOnly("de.robv.android.xposed:api:82")
    compileOnly("de.robv.android.xposed:api:82:sources")

    // AndroidX 注解
    implementation("androidx.annotation:annotation:1.7.1")
}
