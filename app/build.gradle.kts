import java.util.Properties

plugins {
    alias(libs.plugins.android)
    alias(libs.plugins.kotlin)
    alias(libs.plugins.compose)
}

val versionInfo = Properties().apply { file("version.properties").inputStream().use { load(it) } }
val localSigning = Properties().apply {
    val config = rootProject.file("keystore.properties")
    if (config.isFile) config.inputStream().use { load(it) }
}
fun signingValue(env: String, key: String) = providers.environmentVariable(env).orNull
    ?: localSigning.getProperty(key)

val keyPath = signingValue("ANDROID_KEYSTORE_FILE", "storeFile")
val storePass = signingValue("ANDROID_KEYSTORE_PASSWORD", "storePassword")
val aliasName = signingValue("ANDROID_KEY_ALIAS", "keyAlias")
val keyPass = signingValue("ANDROID_KEY_PASSWORD", "keyPassword")
val complete = listOf(keyPath, storePass, aliasName, keyPass).all { !it.isNullOrBlank() }

val requireSigning = tasks.register("requireReleaseSigning") {
    doLast {
        check(complete) { "Missing release signing configuration. See README.md." }
        check(!aliasName.equals("androiddebugkey", ignoreCase = true)) { "Debug key forbidden." }
    }
}

android {
    namespace = "com.gjw.ridetime"
    compileSdk = 35
    buildToolsVersion = "35.0.0"
    defaultConfig {
        applicationId = "com.gjw.ridetime"
        minSdk = 26
        targetSdk = 35
        versionCode = versionInfo.getProperty("versionCode").toInt()
        versionName = versionInfo.getProperty("versionName")
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    signingConfigs {
        if (complete) create("production") {
            storeFile = rootProject.file(requireNotNull(keyPath))
            storePassword = storePass
            keyAlias = aliasName
            keyPassword = keyPass
        }
    }
    buildTypes {
        release { if (complete) signingConfig = signingConfigs.getByName("production") }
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

// Keep manifest inspection, IDE sync and debug independent of release credentials.
tasks.matching { it.name == "packageRelease" || it.name == "assembleRelease" }.configureEach {
    dependsOn(requireSigning)
}
