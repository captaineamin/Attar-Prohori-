# Add project specific ProGuard rules here.
# Keep @Keep annotated Firestore models, Room entities, and serialization metadata intact under R8.

-keepattributes Signature,*Annotation*,EnclosingMethod,InnerClasses
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers @androidx.annotation.Keep class * {
    *;
}

-keep class com.example.data.remote.** { *; }
-keep class com.example.studysquad.** { *; }
-keep class com.example.data.local.*Entity { *; }

-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
-dontwarn org.bouncycastle.**
