plugins {
    id("com.android.application") version "9.5.3"
}

repositories {
    google()
    mavenCentral()
}

android {
    namespace = "com.caoccao.qjs4j.androidsmoke"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.caoccao.qjs4j.androidsmoke"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "android.test.InstrumentationTestRunner"
    }

    useLibrary("android.test.runner")
    useLibrary("android.test.base")
    testBuildType = providers.gradleProperty("androidSmokeBuildType").getOrElse("debug")

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }
}

dependencies {
    implementation(project(":"))
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")
}
