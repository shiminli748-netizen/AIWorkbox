# Shizuku
-keep class rikka.shizuku.** { *; }
-keep class com.ai.workbox.model.** { *; }

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**

# Gson
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.google.gson.** { *; }

# AI Workbox models
-keep class com.ai.workbox.model.** { *; }
