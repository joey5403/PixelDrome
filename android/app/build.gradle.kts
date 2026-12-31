import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("androidx.baselineprofile")
}

android {
    namespace = "com.pixeldrome.player"
    compileSdk = 35

    // Versioning policy: docs/RELEASING.md — versionName is the single source
    // of truth; versionCode (10000*MAJOR + 100*MINOR + PATCH) derives from it.
    // Never hand-compute: the first v1.10.0 upload carried a hand-computed
    // 10100 (below v1.8.1's 10801) and Android refused the "downgrade".
    val appVersionName = "1.14.0"

    defaultConfig {
        applicationId = "com.pixeldrome.player"
        minSdk = 26
        targetSdk = 35
        versionCode = appVersionName.substringBefore('-').split(".")
            .map { it.toInt() }
            .let { (maj, min, patch) -> 10000 * maj + 100 * min + patch }
        versionName = appVersionName
        vectorDrawables.useSupportLibrary = true
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Release signing: fill in android/keystore.properties (never committed),
    // see docs/RELEASING.md. Falls back to debug signing when absent.
    val keystoreProps = Properties().apply {
        val f = rootProject.file("keystore.properties")
        if (f.exists()) f.inputStream().use { load(it) }
    }
    signingConfigs {
        if (keystoreProps.isNotEmpty()) {
            create("release") {
                storeFile = file(keystoreProps["storeFile"] as String)
                storePassword = keystoreProps["storePassword"] as String
                keyAlias = keystoreProps["keyAlias"] as String
                keyPassword = keystoreProps["keyPassword"] as String
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
                ?: signingConfigs.getByName("debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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

    lint {
        lintConfig = file("lint.xml")
    }
}

// --- Friendlier artifact names: PixelDrome-<versionName>[-debug].apk / .aab ---
android.applicationVariants.configureEach {
    val variantName = name
    outputs.configureEach {
        (this as com.android.build.gradle.internal.api.BaseVariantOutputImpl).outputFileName =
            "PixelDrome-$versionName${if (variantName == "debug") "-debug" else ""}.apk"
    }
}
// The bundle task still writes app-<variant>.aab — rename it the same way.
tasks.matching { it.name.startsWith("bundle") }.configureEach {
    val variantName = name.removePrefix("bundle").replaceFirstChar { it.lowercase() }
    val suffix = if (variantName == "debug") "-debug" else ""
    doLast {
        val dir = layout.buildDirectory.dir("outputs/bundle/$variantName").get().asFile
        dir.listFiles()?.filter { it.name.endsWith(".aab") }?.forEach { aab ->
            aab.renameTo(aab.resolveSibling("PixelDrome-${android.defaultConfig.versionName}$suffix.aab"))
        }
    }
}

dependencies {
    // --- AndroidX core ---
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    // --- Compose ---
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.8.4")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // --- Networking (Subsonic API) ---
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-kotlinx-serialization:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // --- Images ---
    implementation("io.coil-kt:coil-compose:2.7.0")

    // --- Storage ---
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // --- Playback (Media3) ---
    implementation("androidx.media3:media3-exoplayer:1.4.1")
    implementation("androidx.media3:media3-session:1.4.1")
    // cache classes (SimpleCache/CacheDataSource/CacheWriter) ship inside media3-datasource

    // --- Unit tests (JVM: ./gradlew test) ---
    testImplementation("junit:junit:4.13.2")

    // --- Instrumented e2e tests (run on device: ./gradlew connectedDebugAndroidTest) ---
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.10.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:core-ktx:1.6.1")
    androidTestImplementation("androidx.test:rules:1.6.1")
    androidTestImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    // --- Startup performance (M12: baseline profile + installer) ---
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    baselineProfile(project(":baselineprofile"))
}
