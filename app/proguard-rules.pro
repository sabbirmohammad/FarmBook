# FarmBook ProGuard / R8 rules
-keepattributes Signature,InnerClasses,EnclosingMethod
-keepattributes *Annotation*

# Kotlinx Serialization routes, domain manifests & backup manifests
-keep class kotlinx.serialization.** { *; }
-keep class com.farmbook.app.core.navigation.** { *; }
-keep class com.farmbook.app.domain.backup.** { *; }
-keep class com.farmbook.app.domain.model.AppUpdateManifest { *; }
-keep class com.farmbook.app.domain.model.GitHubReleaseResponse { *; }
-keep class com.farmbook.app.domain.model.GitHubReleaseAsset { *; }

# Room database & Hilt WorkManager workers
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keepclassmembers class * {
    @androidx.room.TypeConverter *;
}
