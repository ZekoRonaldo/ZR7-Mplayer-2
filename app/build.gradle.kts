plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.kapt")
    id("com.google.dagger.hilt.android")
}


android {
    namespace = "com.example.audioplayer"
    compileSdk = 34


    defaultConfig {
        applicationId = "com.example.audioplayer"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0.0"
        // Which build is on the phone, so a report can name it without guessing. CI sets GITHUB_SHA.
        buildConfigField("String", "GIT_COMMIT", "\"${System.getenv("GITHUB_SHA") ?: "local"}\"")
        buildConfigField("String", "BUILD_TIME", "\"${System.currentTimeMillis()}\"")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }


    signingConfigs {
        create("releaseEnv") {
            val releaseStore = System.getenv("RELEASE_STORE_FILE")
            if (!releaseStore.isNullOrBlank()) {
                storeFile = file(releaseStore)
                storePassword = System.getenv("RELEASE_STORE_PASSWORD")
                keyAlias = System.getenv("RELEASE_KEY_ALIAS")
                keyPassword = System.getenv("RELEASE_KEY_PASSWORD")
            }
        }
    }


    buildTypes {
        debug {
            // Use Gradle's automatically generated debug signing key.
        }
        release {
            isMinifyEnabled = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (!System.getenv("RELEASE_STORE_FILE").isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("releaseEnv")
            }
        }
    }


    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }


    kotlinOptions { jvmTarget = "17" }


    buildFeatures {
        compose = true
        buildConfig = true
    }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.8" }


    // Unit tests run on the JVM without the Android framework, so the framework stubs must return
    // defaults instead of throwing. The view model test builds a mock of the player wrapper, and
    // loading that class touches framework and media3 types.
    testOptions {
        unitTests {
            isReturnDefaultValues = true
            // The screen captures are Robolectric tests that compose the app's own screens, so the
            // test needs the app's resources and theme, not the empty stub.
            isIncludeAndroidResources = true
            // Robolectric normally downloads its android-all jar while the tests run. The jar comes
            // in as a Gradle dependency instead and Robolectric is pointed at that copy, so the
            // tests never depend on that download at run time.
            all {
                it.systemProperty("robolectric.offline", "true")
                it.systemProperty(
                    "robolectric.dependency.dir",
                    layout.buildDirectory.dir("robolectric-deps").get().asFile.absolutePath
                )
                // Real pixels rather than a shadow of them: without this the captures come out blank.
                it.systemProperty("robolectric.graphicsMode", "NATIVE")
                // The capture test prints its PNG as base64 so it can be read out of the build log.
                it.testLogging { events("standardOut", "standardError", "failed") }
            }
        }
    }


    packaging {
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    }
}


kapt { correctErrorTypes = true }


// The framework jar Robolectric would otherwise fetch at test time.
val robolectricAndroidAll: Configuration by configurations.creating

val copyRobolectricAndroidAll by tasks.registering(Copy::class) {
    from(robolectricAndroidAll)
    into(layout.buildDirectory.dir("robolectric-deps"))
}

tasks.withType<Test>().configureEach {
    dependsOn(copyRobolectricAndroidAll)
}

dependencies {
    implementation("androidx.core:core-ktx:1.12.0")
    // The Android 12 splash screen API, so the launch icon comes from the theme instead of a
    // blank window.
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.6.2")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.6.2")
    implementation("androidx.activity:activity-compose:1.8.2")


    implementation(platform("androidx.compose:compose-bom:2023.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    // The track-change fade on Now Playing is the app's one piece of motion so far; the animation
    // artifact is versioned by the same BOM as the rest of Compose.
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")


    implementation("androidx.navigation:navigation-compose:2.7.6")
    implementation("androidx.hilt:hilt-navigation-compose:1.1.0")


    implementation("com.google.dagger:hilt-android:2.50")
    kapt("com.google.dagger:hilt-android-compiler:2.50")


    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    kapt("androidx.room:room-compiler:2.6.1")


    implementation("androidx.datastore:datastore-preferences:1.0.0")


    // Material Components is what provides the DayNight window themes.
    implementation("com.google.android.material:material:1.11.0")


    // Media3 has no BOM artifact, so every media3 dependency carries its own version.
    implementation("androidx.media3:media3-exoplayer:1.1.1")
    implementation("androidx.media3:media3-datasource:1.1.1")
    implementation("androidx.media3:media3-ui:1.1.1")
    implementation("androidx.media3:media3-session:1.1.1")
    implementation("androidx.media3:media3-exoplayer-dash:1.1.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.1.1")
    implementation("androidx.media3:media3-exoplayer-smoothstreaming:1.1.1")


    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    implementation("io.coil-kt:coil-compose:2.6.0")


    testImplementation(kotlin("test"))
    testImplementation("junit:junit:4.13.2")
    // Robolectric supplies the real framework classes where a test needs them, such as Uri for the
    // media item mapping; the rest of the suite still runs against the stubs configured above.
    testImplementation("org.robolectric:robolectric:4.11.1")
    // Must match the SDK the Robolectric tests run on, which is targetSdk (34).
    robolectricAndroidAll("org.robolectric:android-all-instrumented:14-robolectric-10818077-i4")
    testImplementation("org.mockito.kotlin:mockito-kotlin:5.1.0")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.7.3")
    // Compose's own test harness, on the JVM under Robolectric, so a screen can be rendered and
    // captured without a device.
    testImplementation(platform("androidx.compose:compose-bom:2023.10.01"))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
