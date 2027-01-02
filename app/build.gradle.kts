plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
}

fun conf(name: String): String = providers.gradleProperty("academy.$name").orNull.orEmpty().trim()
val keystore: String? = System.getenv("KEYSTORE_FILE")

// Mã AdMob thử nghiệm công khai của Google, dùng cho bản debug.
val testAppId = "ca-app-pub-3940256099942544~3347511713"
val adUnits = listOf(
    Triple("AD_INTERSTITIAL_ID", "admobInterstitialId", "ca-app-pub-3940256099942544/1033173712"),
    Triple("AD_REWARD_ID", "admobRewardId", "ca-app-pub-3940256099942544/5224354917"),
    Triple("AD_BANNER_ID", "admobBannerId", "ca-app-pub-3940256099942544/9214589741"),
    Triple("AD_OPEN_ID", "admobOpenId", "ca-app-pub-3940256099942544/9257395921"),
)

android {
    namespace = "com.ngoquocchung.aikinhdoanhbanhang"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.ngoquocchung.aikinhdoanhbanhang"
        minSdk = 26
        targetSdk = 36
        versionCode = (System.getenv("VERSION_CODE") ?: "1").toInt()
        versionName = "1.0.0"
        buildConfigField("String", "PLAY_LICENSE_KEY", "\"${conf("playLicenseKey")}\"")
        buildConfigField("boolean", "OPEN_PRO", "false")
        buildConfigField("String", "GEMINI_ROOT", "\"https://generativelanguage.googleapis.com\"")
    }

    signingConfigs {
        if (keystore != null) create("release") {
            storeFile = file(keystore)
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = System.getenv("KEY_ALIAS")
            keyPassword = System.getenv("KEY_PASSWORD")
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            // APK tải về để dùng thử mở sẵn PRO. Bản đưa lên Google Play là bản release, vẫn khóa PRO.
            // Thêm -Pacademy.openPro=false để có bản dùng thử khóa PRO, xem được quảng cáo mẫu của Google.
            buildConfigField("boolean", "OPEN_PRO", "${conf("openPro") != "false"}")
            adUnits.forEach { (field, _, test) -> buildConfigField("String", field, "\"$test\"") }
            manifestPlaceholders["admobAppId"] = testAppId
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Chưa có mã thật thì tắt quảng cáo, không dùng mã thử trong bản phát hành.
            adUnits.forEach { (field, name, _) -> buildConfigField("String", field, "\"${conf(name)}\"") }
            manifestPlaceholders["admobAppId"] = conf("admobAppId").ifEmpty { testAppId }
            if (keystore != null) signingConfig = signingConfigs.getByName("release")
        }
        // Chỉ dùng trên máy ảo để chụp màn hình bài PRO. Không bao giờ đưa bản này lên Google Play.
        create("thu") {
            initWith(getByName("release"))
            matchingFallbacks += "release"
            applicationIdSuffix = ".thu"
            // Gọi tới máy chủ giả tools/may_chu_gia.py để thử trợ lý giọng nói mà không cần key thật.
            buildConfigField("String", "GEMINI_ROOT", "\"http://10.0.2.2:8765\"")
            buildConfigField("boolean", "OPEN_PRO", "true")
        }
    }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    lint { abortOnError = true; checkReleaseBuilds = true; disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion") }
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.10.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.navigation:navigation-compose:2.9.5")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.9.4")
    implementation("androidx.room:room-runtime:2.8.2")
    implementation("androidx.room:room-ktx:2.8.2")
    ksp("androidx.room:room-compiler:2.8.2")
    implementation("androidx.datastore:datastore-preferences:1.1.7")
    implementation("androidx.work:work-runtime-ktx:2.10.5")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("com.android.billingclient:billing:8.0.0")
    implementation("com.google.android.gms:play-services-ads:24.7.0")
    implementation("com.google.android.ump:user-messaging-platform:4.0.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
}
