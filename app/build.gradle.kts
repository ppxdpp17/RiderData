plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.androidx.navigation.safeargs)
}

android {
    namespace = "com.example.appdrawer"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.appdrawer"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    kotlinOptions {
        jvmTarget = "1.8"
    }
}

dependencies {

    implementation(libs.kotlin.stdlib)
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation("com.github.anastr:speedviewlib:1.5.4")
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)

    //Update para usar a API mais recente da câmara
    val cameraxVersion = "1.3.1"
    implementation("androidx.camera:camera-core:${cameraxVersion}")
    implementation("androidx.camera:camera-camera2:${cameraxVersion}")
    implementation("androidx.camera:camera-lifecycle:${cameraxVersion}")
    implementation("androidx.camera:camera-video:${cameraxVersion}")
    implementation("androidx.camera:camera-view:${cameraxVersion}")
    implementation("androidx.camera:camera-extensions:${cameraxVersion}")

    //Dependências relativas à nav-bar que está no fundo da tela principal da aplicação
    val nav_version = "2.7.7"
    implementation("androidx.navigation:navigation-fragment:$nav_version")
    implementation("androidx.navigation:navigation-ui:$nav_version")

    //Dependência relativa ao gráfico
    implementation("com.github.PhilJay:MPAndroidChart:v3.1.0")

    //Dependência relativa ao mapa
    implementation("org.osmdroid:osmdroid-android:6.1.18")

    //Dependências relativas ao servidor
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)

    //Dependências para ligar o MapFragment ao SensorFragment
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.livedata)

    //Dependências relativas ao GPS
    implementation("com.google.android.gms:play-services-location:21.3.0")
}