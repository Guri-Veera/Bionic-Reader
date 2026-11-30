plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.example.bionic.core.pdf"
    compileSdk {
        version = release(37)
    }
    defaultConfig {
        minSdk = 24
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(project(":core:model"))
    implementation(project(":core:bionic"))
    implementation(libs.pdfbox.android)
    implementation(libs.kotlinx.coroutines.android)
}

