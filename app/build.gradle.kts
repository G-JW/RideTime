plugins {
    alias(libs.plugins.android)
    alias(libs.plugins.kotlin)
    alias(libs.plugins.compose)
}

android {
    namespace = "com.gjw.ridetime"
    compileSdk = 35
    buildToolsVersion = "35.0.0"
    defaultConfig {
        applicationId = "com.gjw.ridetime"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildTypes {
        debug { applicationIdSuffix = ".debug" }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin { jvmToolchain(17) }

dependencies {
    implementation(platform(libs.bom))
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.viewmodel)
    implementation(libs.runtime)
    implementation(libs.datastore)
    implementation(libs.coroutines)
    testImplementation(libs.junit)
    testImplementation(libs.testing)
    androidTestImplementation(platform(libs.bom))
    androidTestImplementation(libs.uitest)
    androidTestImplementation(libs.runner)
    debugImplementation(libs.manifest)
}
