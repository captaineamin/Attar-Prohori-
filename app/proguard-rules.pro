# SOLDIER Release R8 / ProGuard Rules
# Keep @Keep annotated models, Room entities, Firestore DTOs, KMP shared classes, and AppWidgets intact.

-keepattributes Signature,*Annotation*,EnclosingMethod,InnerClasses
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers @androidx.annotation.Keep class * {
    *;
}

# Remote & domain models (Firestore reflection + serialization)
-keep class com.example.data.remote.** { *; }
-keep class com.example.studysquad.** { *; }
-keep class com.example.soul.** { *; }
-keep class com.example.campus.** { *; }
-keep class com.example.examos.** { *; }
-keep class com.example.sentinel.** { *; }
-keep class com.example.xdr.** { *; }
-keep class com.example.data.local.*Entity { *; }
-keep class com.attarprohori.shared.** { *; }
-keep class com.omnishield.xdr.** { *; }

# Home-screen widgets & system services/receivers
-keep class com.example.widget.** { *; }
-keep class com.example.protection.GuardAccessibilityService { *; }
-keep class com.example.protection.GuardDeviceAdminReceiver { *; }
-keep class com.example.protection.GuardNotificationListenerService { *; }
-keep class com.example.protection.LocalShieldVpnService { *; }
-keep class com.example.alarm.BootReceiver { *; }
-keep class com.example.alarm.AlarmReceiver { *; }
-keep class com.example.soldier.PrayerSilenceReceiver { *; }

# Suppress optional TLS / crypto provider warnings
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn org.bouncycastle.**
