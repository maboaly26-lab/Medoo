# Keep networking, model & updater classes if minifyEnabled is turned on later
-keep class com.gradproject.routery.model.** { *; }
-keep class com.gradproject.routery.updater.** { *; }
-dontwarn okhttp3.**
