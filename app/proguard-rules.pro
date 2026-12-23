# KrishiNest AI — R8 / ProGuard Release Rules (Section 1.6)

# Keep org.json, backend DTOs, and domain data classes
-keep class com.krishinest_ai.data.** { *; }
-keep class com.krishinest_ai.backend.** { *; }

# Keep Firebase Auth & Firebase Messaging services and models
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-keep class com.krishinest_ai.notifications.** { *; }
-keep class com.krishinest_ai.widget.** { *; }

# OkHttp / Okio
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**

# Keep source file names and line numbers for Crashlytics / readable stack traces
-keepattributes SourceFile,LineNumberTable,Signature,InnerClasses,EnclosingMethod
-renamesourcefileattribute SourceFile
