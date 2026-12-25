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

android {
    namespace = "io.github.xinya28.nnuhelper"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "io.github.xinya28.nnuhelper"
        minSdk = 26
        targetSdk = 37
        versionCode = 2
        versionName = "1.1.0"

        buildConfigField("String", "NNU_SIGN_SECRET", secretField("NNU_SIGN_SECRET"))
        buildConfigField("String", "NNU_UWC_DES_KEY", secretField("NNU_UWC_DES_KEY"))
        buildConfigField("String", "NNU_UWC_MERCHANT_KEY", secretField("NNU_UWC_MERCHANT_KEY"))
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = false
            // GitHub Actions 发布构建使用自动生成的 debug keystore 签名（无需把发布密钥放进仓库）。
            signingConfig = signingConfigs.getByName("debug")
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
}

dependencies {
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("top.yukonga.miuix.kmp:miuix-ui:$miuixVersion")
    implementation("top.yukonga.miuix.kmp:miuix-preference:$miuixVersion")
    implementation("top.yukonga.miuix.kmp:miuix-icons-symbol:$miuixVersion")
    implementation("top.yukonga.miuix.kmp:miuix-blur:$miuixVersion")
    implementation("top.yukonga.miuix.kmp:miuix-squircle:$miuixVersion")
    implementation("top.yukonga.miuix.kmp:miuix-nav:$miuixVersion")
    implementation("top.yukonga.miuix.kmp:miuix-glass:$miuixVersion")
    implementation("top.yukonga.miuix.kmp:miuix-material:$miuixVersion")
    // Material 样式严格使用 Compose Material 3 组件（版本与 CMP 1.13.0 对齐）
    implementation("org.jetbrains.compose.material3:material3:1.13.0")
}
