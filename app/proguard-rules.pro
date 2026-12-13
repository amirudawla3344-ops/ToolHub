# ToolHub ProGuard Rules

# Keep Hilt generated classes
-keep class dagger.hilt.** { *; }
-keep class com.toolhub.**Hilt** { *; }

# Keep Room entities and DAOs
-keep class com.toolhub.model.** { *; }

# Keep Retrofit/Gson models
-keep class com.toolhub.network.** { *; }
-keep class com.toolhub.model.GitHub** { *; }

# Keep Kotlin coroutines
-keep class kotlinx.coroutines.** { *; }

# Keep Coil
-keep class coil.** { *; }

# Keep OkHttp
-keep class okhttp3.** { *; }
-keep class okio.** { *; }

# Keep AndroidX
-keep class androidx.** { *; }

# Keep Material3
-keep class com.google.android.material.** { *; }

# Keep Hilt ViewModels
-keep class androidx.lifecycle.ViewModelProvider { *; }

# Keep serialization
-keep class kotlinx.serialization.** { *; }

# Keep reflection for Room
-keep class * extends androidx.room.RoomDatabase { *; }

# Don't warn about missing classes
-dontwarn kotlinx.coroutines.**
-dontwarn coil.**
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn androidx.**
-dontwarn com.google.android.material.**
-dontwarn dagger.hilt.**