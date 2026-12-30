import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension
import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val keyPropsFile = rootProject.file("key.properties")
val keyProps = Properties().apply {
    if (keyPropsFile.exists()) FileInputStream(keyPropsFile).use { load(it) }
}

val releaseVersionCode = 98
val releaseVersionName = "1.0.10"
val betaBaseVersionName = releaseVersionName.substringBeforeLast('.') + "." + (releaseVersionName.substringAfterLast('.').toIntOrNull()?.plus(1) ?: 1)
val betaVersionFile = rootProject.file("build/beta-version.properties")
val betaProps = Properties().apply {
    if (betaVersionFile.exists()) FileInputStream(betaVersionFile).use { load(it) }
}
val requestedTaskNames = gradle.startParameter.taskRequests.flatMap { it.args }.map { it.substringAfterLast(':') }
val debugApkRequested = requestedTaskNames.any { it in setOf("assembleDebug", "installDebug") }
val releaseApkRequested = "assembleRelease" in requestedTaskNames
val savedMaxVersionCode = betaProps.getProperty("versionCode")?.toIntOrNull() ?: (releaseVersionCode - 1)
val savedBetaNumber = betaProps.getProperty("betaVersion")?.toIntOrNull() ?: 0
val nextDebugVersionCode = maxOf(savedMaxVersionCode + 1, releaseVersionCode + 1)
val nextBetaNumber = savedBetaNumber + 1
if (debugApkRequested) {
    betaVersionFile.parentFile.mkdirs()
    betaVersionFile.writeText("versionCode=$nextDebugVersionCode\nbetaVersion=$nextBetaNumber\n")
} else if (releaseApkRequested) {
    betaVersionFile.parentFile.mkdirs()
    betaVersionFile.writeText("versionCode=${maxOf(savedMaxVersionCode, releaseVersionCode)}\nbetaVersion=0\n")
}
val betaVersionName = "$betaBaseVersionName-beta.$nextBetaNumber"

android {
    namespace = "com.yiyu.app"
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "com.yiyu.app"
        minSdk = 24
        targetSdk = 37
        versionCode = if (debugApkRequested) nextDebugVersionCode else releaseVersionCode
        versionName = if (debugApkRequested) betaVersionName else releaseVersionName
    }

    signingConfigs {
        create("yiyuSigning") {
            if (keyPropsFile.exists()) {
                storeFile = file(keyProps.getProperty("storeFile"))
                storePassword = keyProps.getProperty("storePassword")
                keyAlias = keyProps.getProperty("keyAlias")
                keyPassword = keyProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = if (keyPropsFile.exists()) signingConfigs.getByName("yiyuSigning") else signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = false
            // debug 与 release 统一优先使用 key.properties 中已配置的同一把密钥，缺失才回退默认 debug 签名
            signingConfig = if (keyPropsFile.exists()) signingConfigs.getByName("yiyuSigning") else signingConfigs.getByName("debug")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    testOptions {
        unitTests.all {
            it.jvmArgs("-Dfile.encoding=UTF-8")
        }
    }

    packaging {
        resources {
            excludes += setOf(
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE",
                "META-INF/LICENSE.txt",
                "META-INF/NOTICE",
                "META-INF/NOTICE.txt",
                "META-INF/ASL2.0",
            )
        }
    }
}

extensions.configure<KotlinAndroidProjectExtension>("kotlin") {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_21)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.miuix.nav)

    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.foundation)
    implementation(libs.compose.foundation.layout)
    implementation(libs.compose.runtime)
    implementation(libs.compose.runtime.saveable)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.kyant.backdrop)
    implementation(libs.kyant.shapes)
    implementation(libs.coil.compose)
    implementation(libs.coil.gif)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.jsoup)

    testImplementation(libs.junit)
    testImplementation(libs.org.json)
}
