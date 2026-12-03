plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.autovolume"
    compileSdk = 36
    buildToolsVersion = "36.1.0"

    defaultConfig {
        applicationId = "com.autovolume"
        minSdk = 29
        targetSdk = 35
        versionCode = 2
        versionName = "0.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    // 签名配置：优先使用环境变量/CI Secrets，否则使用本地 release.keystore。
    // 若两者都没有，release 构建回退到 debug 签名，保证 CI 在缺少密钥时仍能打包。
    // GitHub Actions 未配置的 Secrets 会变成空字符串，必须视为未设置，
    // 否则 file("") 会解析成项目目录并误判为密钥存在，导致 release 签名失败。
    fun env(name: String): String? = System.getenv(name)?.takeIf { it.isNotBlank() }

    val releaseKeystorePath = env("KEYSTORE_FILE") ?: "../release.keystore"
    val releaseKeystoreFile = file(releaseKeystorePath)
    val hasReleaseKeystore = releaseKeystoreFile.isFile
    val hasReleaseSecrets = env("KEYSTORE_PASSWORD") != null || env("KEY_ALIAS") != null

    signingConfigs {
        create("release") {
            storeFile = releaseKeystoreFile
            storePassword = env("KEYSTORE_PASSWORD") ?: "autovolume123"
            keyAlias = env("KEY_ALIAS") ?: "autovolume"
            keyPassword = env("KEY_PASSWORD") ?: "autovolume123"
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            // 缺少 release 密钥时回退到 debug 签名，保证 CI 在只有源码时也能打包。
            signingConfig = if (hasReleaseKeystore && hasReleaseSecrets) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    // ABI 分割：只打包 arm64 架构
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a")
            isUniversalApk = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    // 语言资源：只保留中文和英文
    androidResources {
        localeFilters += listOf("zh-rCN", "zh-rTW", "en")
    }
}

dependencies {
    // Core Android
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-service:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")

    // Jetpack Compose BOM
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    // 只使用需要的图标（替代 material-icons-extended，节省 ~15MB）
    implementation("androidx.compose.material:material-icons-core")

    // Navigation Compose
    implementation("androidx.navigation:navigation-compose:2.8.5")

    // DataStore Preferences
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // Lifecycle ViewModel Compose
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    // Coroutines
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // ==================== 单元测试 ====================
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    testImplementation("org.mockito:mockito-core:5.14.2")
    testImplementation("org.mockito.kotlin:mockito-kotlin:5.4.0")

    // Debug
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
