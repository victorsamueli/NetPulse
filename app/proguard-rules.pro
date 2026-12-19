# Keep kotlinx.serialization metadata & generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.netpulse.app.domain.**$$serializer { *; }
-keepclassmembers class com.netpulse.app.domain.** { *** Companion; }

# WorkManager & internal Room database reflective instantiation
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep class androidx.work.impl.WorkDatabase_Impl { <init>(); *; }
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.InputMerger { public <init>(); }
-keep class com.netpulse.app.service.SpeedWatchdogWorker { *; }
-keep class com.netpulse.app.service.NetPulseAccessibilityService { *; }

# OkHttp / Okio optional references
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
