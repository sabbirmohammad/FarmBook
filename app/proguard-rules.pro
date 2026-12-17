# FarmBook ProGuard / R8 rules
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes *Annotation*

# Kotlinx Serialization routes & backup manifests
-keep class kotlinx.serialization.** { *; }
-keep class com.farmbook.app.core.navigation.** { *; }
-keep class com.farmbook.app.domain.backup.** { *; }

# Room database & Hilt WorkManager workers
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keepclassmembers class * {
    @androidx.room.TypeConverter *;
}
