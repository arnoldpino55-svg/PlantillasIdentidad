plugins { id("com.android.application") }

android {
    namespace = "com.arnold.plantillasid"
    compileSdk = 36
    buildToolsVersion = "36.0.0"
    defaultConfig {
        applicationId = "com.arnold.plantillasid"
        minSdk = 29
        targetSdk = 34
        versionCode = 2
        versionName = "1.1-rango-multi"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildTypes {
        getByName("release") { isMinifyEnabled = false }
    }
    testOptions { unitTests.isReturnDefaultValues = true }
}

dependencies {
    implementation("com.google.android.material:material:1.12.0")
    testImplementation("junit:junit:4.13.2")
}
