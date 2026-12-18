buildscript {
    ext {
        compose_version = "1.6.7"
        kotlin_version = "1.9.22"
        coroutines_version = "1.8.0"
        room_version = "2.6.1"
        hilt_version = "2.48"
        retrofit_version = "2.11.0"
        okhttp_version = "4.12.0"
        coil_version = "2.6.0"
        material3_version = "1.3.0"
        activity_version = "1.9.0"
        lifecycle_version = "2.7.0"
        navigation_version = "2.7.7"
    }
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        classpath("com.android.tools.build:gradle:8.4.0")
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:$kotlin_version")
        classpath("com.google.dagger:hilt-android-gradle-plugin:$hilt_version")
    }
}

allprojects {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}

tasks.register("clean", Delete::class) {
    delete(rootProject.buildDir)
}