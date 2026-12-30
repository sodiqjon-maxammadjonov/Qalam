import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

val metadata = Properties().apply {
    rootProject.file("config/app.properties").reader(Charsets.UTF_8).use { load(it) }
}
fun metadataValue(key: String) = requireNotNull(metadata.getProperty(key)) { "Missing app property $key" }
val displayName = metadataValue("name")
val telegramUrl = metadataValue("telegramUrl")
val releaseVersion = metadataValue("versionName")
val releaseCode = providers.gradleProperty("sumoriCode").orNull?.toInt()
    ?: metadataValue("versionCode").toInt()
require(telegramUrl.matches(Regex("""https://t[.]me/[A-Za-z0-9_+/-]+"""))) {
    "Use an HTTPS t.me channel URL in config/app.properties"
}
require(displayName.matches(Regex("""[\p{L}\p{N}][\p{L}\p{N} ._-]{0,30}"""))) {
    "Use a short name suitable for Android labels, filenames and Excel sheets"
}

android {
    namespace = "com.mukhammadsodikh.uz.qalam"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    defaultConfig {
        applicationId = "com.mukhammadsodikh.uz.qalam"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        minSdk = metadataValue("minSdk").toInt()
        targetSdk = metadataValue("targetSdk").toInt()
        versionCode = releaseCode
        versionName = releaseVersion
        resValue("string", "app_name", displayName)
        resValue("string", "telegram_channel_url", telegramUrl)
        resValue("string", "app_version_name", releaseVersion)
        resValue("integer", "app_version_code", releaseCode.toString())
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    androidResources { noCompress += "ogg" }
    buildFeatures {
        compose = true
        buildConfig = false
        resValues = true
    }
    testOptions { unitTests.isIncludeAndroidResources = true }
}

room { schemaDirectory("$projectDir/schemas") }

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.biometric)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.exifinterface)
    implementation(libs.mlkit.text)
    implementation(libs.tess.android)
    implementation(libs.zxing.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    testImplementation(libs.junit)
    testImplementation(libs.json)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
