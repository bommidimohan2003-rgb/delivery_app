import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.payent.delivery"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.payent.delivery"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val mapsApiKey: String = (project.findProperty("PAYENT_MAPS_API_KEY") as? String) ?: ""
        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey
    }

    val debugBaseUrl: String = (project.findProperty("PAYENT_API_BASE_URL_DEBUG") as? String)?.takeIf { it.isNotBlank() } ?: "http://10.0.2.2:8001/"
    val stagingBaseUrl: String = (project.findProperty("PAYENT_API_BASE_URL_STAGING") as? String)?.takeIf { it.isNotBlank() } ?: ""
    val releaseBaseUrl: String = (project.findProperty("PAYENT_API_BASE_URL_RELEASE") as? String)?.takeIf { it.isNotBlank() } ?: ""

    buildTypes {
        debug {
            buildConfigField("String", "BASE_URL", "\"$debugBaseUrl\"")
        }
        create("staging") {
            initWith(getByName("debug"))
            buildConfigField("String", "BASE_URL", "\"$stagingBaseUrl\"")
            matchingFallbacks += listOf("debug")
        }
        release {
            buildConfigField("String", "BASE_URL", "\"$releaseBaseUrl\"")
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    testOptions {
        unitTests {
            isReturnDefaultValues = true
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    // Google Maps SDK for Compose
    implementation("com.google.maps.android:maps-compose:4.3.3")
    implementation("com.google.android.gms:play-services-maps:19.0.0")

    // Network
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging.interceptor)

    // DataStore, Security & Coroutines
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.security.crypto)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

tasks.register("adbReverseDebugPort") {
    group = "execution"
    description = "Forwards emulator/device tcp:8001 to host localhost:8001 for debug builds."
    outputs.upToDateWhen { false }
    doLast {
        val localProps = Properties().apply {
            val f = rootProject.file("local.properties")
            if (f.exists()) f.inputStream().use { load(it) }
        }
        val sdkDir = localProps.getProperty("sdk.dir")
            ?: System.getenv("ANDROID_HOME")
            ?: System.getenv("ANDROID_SDK_ROOT")
        val adbCandidate = if (!sdkDir.isNullOrBlank()) {
            val isWin = System.getProperty("os.name").lowercase().contains("win")
            file("$sdkDir/platform-tools/${if (isWin) "adb.exe" else "adb"}")
        } else null
        val adbExe = adbCandidate?.takeIf { it.exists() }?.absolutePath ?: "adb"
        try {
            val listProc = ProcessBuilder(adbExe, "devices")
                .redirectErrorStream(true)
                .start()
            val devicesOut = listProc.inputStream.bufferedReader().readText()
            listProc.waitFor()

            val serials = devicesOut.lineSequence()
                .drop(1)
                .map { it.trim() }
                .filter { it.endsWith("\tdevice") || it.endsWith(" device") }
                .map { it.split(Regex("\\s+")).first() }
                .toList()

            for (serial in serials) {
                val revProc = ProcessBuilder(adbExe, "-s", serial, "reverse", "tcp:8001", "tcp:8001")
                    .redirectErrorStream(true)
                    .start()
                revProc.waitFor()
                if (revProc.exitValue() == 0) {
                    logger.lifecycle("adb reverse tcp:8001 tcp:8001 enabled for $serial")
                }
            }
        } catch (e: Exception) {
            logger.info("Skipping adb reverse tcp:8001: ${e.message}")
        }
    }
}

tasks.configureEach {
    if (name == "preDebugBuild" || name == "installDebug") {
        dependsOn("adbReverseDebugPort")
    }
}
