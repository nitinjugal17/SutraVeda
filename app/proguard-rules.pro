# SutraVeda Release ProGuard / R8 Rules

# Preserve readable stack traces for release crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Room Database, Entities & DAOs
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keepclassmembers class * {
    @androidx.room.* <methods>;
}

# Preserve SutraVeda domain models, engine JSON DTOs & local server models
-keep class com.nitinjugal.sutraveda.model.** { *; }
-keep class com.nitinjugal.sutraveda.engine.LocalServerState { *; }
-keep class com.nitinjugal.sutraveda.engine.ServerRequestLog { *; }
-keep class com.nitinjugal.sutraveda.engine.LoopbackResponse { *; }

# Preserve Android BroadcastReceivers & entry Activity
-keep class com.nitinjugal.sutraveda.MainActivity { *; }
-keep class com.nitinjugal.sutraveda.notifications.DashaReminderReceiver { *; }

# Coil image loading
-dontwarn coil.**

# Keep org.json intact if referenced dynamically
-dontwarn org.json.**

# Kotlin Coroutines & DataStore
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# Suppress harmless optional desktop/JDK warnings from dependencies
-dontwarn java.lang.management.**
-dontwarn javax.annotation.**
