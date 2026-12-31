import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val miuixVersion = "0.9.5-rc06"

// 签名盐值与 UWC 协议固定口令不随仓库分发：本地通过仓库根目录 secrets.properties 或同名环境变量注入。
val localSecrets = Properties().apply {
    val f = rootProject.file("secrets.properties")
    // 必须按 UTF-8 读取：Properties.load(InputStream) 使用 ISO-8859-1，
    // 会把含中文的固定口令（UWC merchantKey）读成乱码，导致接口返回“签名不匹配”。
    if (f.exists()) f.inputStream().reader(Charsets.UTF_8).use { load(it) }
}

fun secretField(name: String, envName: String = name): String {
    val raw = localSecrets.getProperty(name) ?: System.getenv(envName) ?: ""
    val escaped = raw.replace("\\", "\\\\").replace("\"", "\\\"")
    return "\"$escaped\""
}

// 发布签名：优先读取仓库根目录 keystore.properties（不入库），其次读取同名环境变量。
// 四项齐全且密钥库文件存在时使用 release 签名；否则回退 debug 签名，保证克隆后可直接构建。
val releaseKeystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().reader(Charsets.UTF_8).use { load(it) }
}

fun releaseSigningValue(propName: String, envName: String): String =
    releaseKeystoreProps.getProperty(propName)?.takeIf { it.isNotBlank() }
        ?: System.getenv(envName)?.takeIf { it.isNotBlank() }
        ?: ""

val releaseStoreFileRaw = releaseSigningValue("storeFile", "NH_RELEASE_STORE_FILE")
val releaseStorePassword = releaseSigningValue("storePassword", "NH_RELEASE_STORE_PASSWORD")
val releaseKeyAlias = releaseSigningValue("keyAlias", "NH_RELEASE_KEY_ALIAS")
val releaseKeyPassword = releaseSigningValue("keyPassword", "NH_RELEASE_KEY_PASSWORD")
val releaseKeystoreFile = releaseStoreFileRaw.takeIf { it.isNotBlank() }?.let { rootProject.file(it) }
val hasReleaseSigning = releaseKeystoreFile != null &&
    releaseKeystoreFile.exists() &&
    releaseStorePassword.isNotBlank() &&
    releaseKeyAlias.isNotBlank() &&
    releaseKeyPassword.isNotBlank()

android {
    namespace = "io.github.xinya28.Nh"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "io.github.xinya28.Nh"
        minSdk = 26
        targetSdk = 37
        versionCode = 19
        versionName = "0.7.0"

        buildConfigField("String", "NNU_SIGN_SECRET", secretField("NNU_SIGN_SECRET"))
        buildConfigField("String", "NNU_UWC_DES_KEY", secretField("NNU_UWC_DES_KEY"))
        buildConfigField("String", "NNU_UWC_MERCHANT_KEY", secretField("NNU_UWC_MERCHANT_KEY"))
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = releaseKeystoreFile
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
        // 固定 debug 签名：使用仓库根目录入库的 debug.keystore（标准公开调试密钥），
        // 避免 CI runner 每次生成新 debug keystore 导致 debug APK 无法互相覆盖安装。
        val debugKeystoreFile = rootProject.file("debug.keystore")
        if (debugKeystoreFile.exists()) {
            maybeCreate("debug").apply {
                storeFile = debugKeystoreFile
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
            // debug 与 release 使用不同 applicationId，避免两个版本互相覆盖安装。
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // 发布签名：本地通过根目录 keystore.properties 或 NH_RELEASE_* 环境变量提供，
            // GitHub Actions 通过 Secrets 注入；未配置时回退 debug 签名以便克隆后直接构建。
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            } else {
                logger.lifecycle("未配置发布签名，release 使用 debug 签名；见 BUILD.md")
                signingConfig = signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // 按 ABI 分流打包用 productFlavor 实现（每个 ABI 单独一个 APK，可各自携带不同的图标资源，
    // 例如 32 位 armeabi-v7a 图标带右下角斜线）；不再使用 splits.abi（splits 各 APK 共享同一套资源）。
    flavorDimensions += "abi"
    productFlavors {
        create("arm64") {
            dimension = "abi"
            ndk {
                abiFilters += "arm64-v8a"
            }
        }
        create("arm32") {
            dimension = "abi"
            ndk {
                abiFilters += "armeabi-v7a"
            }
        }
    }
}

// 每个变体（arm64Debug / arm64Release / arm32Debug / arm32Release）从 src/icon/<variant>/res
// 挂载各自的桌面图标资源（ic_launcher_foreground / ic_launcher_monochrome），只影响 launcher 图标。
androidComponents {
    onVariants { variant ->
        variant.sources.res?.addStaticSourceDirectory("src/icon/${variant.name}/res")
    }
}

dependencies {
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.compose.material3:material3:1.5.0")
    implementation("androidx.navigationevent:navigationevent:1.2.0")
    implementation("androidx.navigationevent:navigationevent-compose:1.2.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
    implementation("org.lsposed.hiddenapibypass:hiddenapibypass:6.2")
    implementation("com.google.zxing:core:3.5.3")
    implementation("top.yukonga.miuix.kmp:miuix-ui:$miuixVersion")
    implementation("top.yukonga.miuix.kmp:miuix-preference:$miuixVersion")
    implementation("top.yukonga.miuix.kmp:miuix-icons-symbol:$miuixVersion")
    implementation("top.yukonga.miuix.kmp:miuix-blur:$miuixVersion")
    implementation("top.yukonga.miuix.kmp:miuix-squircle:$miuixVersion")
    implementation("top.yukonga.miuix.kmp:miuix-nav:$miuixVersion")
    implementation("top.yukonga.miuix.kmp:miuix-glass:$miuixVersion")
    implementation("top.yukonga.miuix.kmp:miuix-material:$miuixVersion")
}
