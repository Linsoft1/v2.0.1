plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val signingVariables = listOf(
    "LINSOFT_ANDROID_KEYSTORE",
    "LINSOFT_ANDROID_STORE_PASSWORD",
    "LINSOFT_ANDROID_KEY_ALIAS",
    "LINSOFT_ANDROID_KEY_PASSWORD",
)
val signingValues = signingVariables.associateWith { System.getenv(it)?.takeIf(String::isNotBlank) }
require(signingValues.values.all { it == null } || signingValues.values.all { it != null }) {
    "Provide all four LINSOFT_ANDROID signing environment variables or none."
}

android {
    namespace = "sk.linsoft.browser"
    compileSdk = 35

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    if (signingValues.values.all { it != null }) {
        signingConfigs {
            create("linsoftRelease") {
                storeFile = file(signingValues.getValue("LINSOFT_ANDROID_KEYSTORE")!!)
                storePassword = signingValues.getValue("LINSOFT_ANDROID_STORE_PASSWORD")
                keyAlias = signingValues.getValue("LINSOFT_ANDROID_KEY_ALIAS")
                keyPassword = signingValues.getValue("LINSOFT_ANDROID_KEY_PASSWORD")
            }
        }
        buildTypes.getByName("release").signingConfig = signingConfigs.getByName("linsoftRelease")
    }

    defaultConfig {
        applicationId = "sk.linsoft.browser"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
}

dependencies {
    implementation("androidx.webkit:webkit:1.12.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
}
