plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.plantogether.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.plantogether.app"
        minSdk = 26
        targetSdk = 37
        versionCode = 19
        versionName = "0.19"

        // 打「装完就能用」的包时，把后端地址烧进 APK（可以用逗号隔开写多个候选）：
        //   gradle assembleDebug \
        //     -Pplantogether.defaultBaseUrl=http://10.252.149.89:8080,http://26.161.98.176:8080
        // 不传就留空，运行时只用 http://127.0.0.1:8080/（配 adb reverse 的调试场景）。
        // App 启动时会挨个试，谁先答话用谁；用户在「服务器设置」里改过的地址优先级最高。
        val bakedBaseUrl = (project.findProperty("plantogether.defaultBaseUrl") as String?)
            ?.trim()
            .orEmpty()
        buildConfigField("String", "BAKED_BASE_URL", "\"$bakedBaseUrl\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true   // 为了让 BAKED_BASE_URL 能烧进 APK
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2026.09.00")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    implementation("androidx.activity:activity-compose:1.13.0")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")

    implementation("androidx.navigation:navigation-compose:2.10.2")

    implementation("androidx.datastore:datastore-preferences:1.2.1")

    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    implementation("com.squareup.okhttp3:okhttp-sse:4.12.0")
    implementation("com.google.zxing:core:3.5.3")

    testImplementation("junit:junit:4.13.2")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
