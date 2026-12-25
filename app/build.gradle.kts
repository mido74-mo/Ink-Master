plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// Release signing secrets are read from Gradle properties (~/.gradle/gradle.properties)
// or environment variables, never from this repository. Leave all four unset to build
// an unsigned release APK; set all four to produce a signed release APK.
val releaseSigningKeys = listOf(
    "INKMASTER_RELEASE_STORE_FILE",
    "INKMASTER_RELEASE_STORE_PASSWORD",
    "INKMASTER_RELEASE_KEY_ALIAS",
    "INKMASTER_RELEASE_KEY_PASSWORD"
)

fun releaseSigningValue(key: String): String? =
    providers.gradleProperty(key).orNull ?: providers.environmentVariable(key).orNull

val rawReleaseSigningValues = releaseSigningKeys.associateWith { releaseSigningValue(it) }
val providedReleaseSigningKeys = rawReleaseSigningValues.filterValues { !it.isNullOrBlank() }.keys
val hasReleaseSigning = providedReleaseSigningKeys.isNotEmpty()
if (hasReleaseSigning && providedReleaseSigningKeys.size != releaseSigningKeys.size) {
    val missing = releaseSigningKeys - providedReleaseSigningKeys
    throw GradleException(
        "Incomplete release signing configuration. Missing: ${missing.joinToString()}. " +
            "Set all INKMASTER_RELEASE_* Gradle properties or environment variables, or none."
    )
}
val releaseSigningValues: Map<String, String> = if (hasReleaseSigning) {
    releaseSigningKeys.associateWith { key ->
        rawReleaseSigningValues.getValue(key)
            ?: throw GradleException("Missing release signing value for $key.")
    }
} else {
    emptyMap()
}
if (hasReleaseSigning) {
    val storePath = releaseSigningValues.getValue("INKMASTER_RELEASE_STORE_FILE")
    if (!file(storePath).isFile) {
        throw GradleException("Release keystore file not found: $storePath")
    }
}

android {
    namespace = "app.inkmaster"
    compileSdk = 36
    buildToolsVersion = "35.0.0"

    defaultConfig {
        applicationId = "app.inkmaster"
        minSdk = 26
        targetSdk = 36
        versionCode = 3
        versionName = "0.3.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseSigningValues.getValue("INKMASTER_RELEASE_STORE_FILE"))
                storePassword = releaseSigningValues.getValue("INKMASTER_RELEASE_STORE_PASSWORD")
                keyAlias = releaseSigningValues.getValue("INKMASTER_RELEASE_KEY_ALIAS")
                keyPassword = releaseSigningValues.getValue("INKMASTER_RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

tasks.withType<Test>().configureEach {
    // Unit tests read shipped content assets and the golden corpus through relative
    // paths; declare them as inputs so changing content re-runs the tests.
    inputs.dir("src/main/assets")
        .withPropertyName("shippedAssets")
        .withPathSensitivity(org.gradle.api.tasks.PathSensitivity.RELATIVE)
    inputs.dir(rootProject.file("tools/fixtures"))
        .withPropertyName("goldenFixtures")
        .withPathSensitivity(org.gradle.api.tasks.PathSensitivity.RELATIVE)
    // Decoding the multi-megabyte shipped JSON bundles needs a little more headroom.
    maxHeapSize = "1g"
}

dependencies {
    implementation(project(":domain"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(kotlin("test"))
}
