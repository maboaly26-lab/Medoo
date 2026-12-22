# Keep networking, model, driver & updater classes for release builds
-keep class com.gradproject.routery.model.** { *; }
-keep class com.gradproject.routery.updater.** { *; }
-keep class com.gradproject.routery.drivers.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn com.google.errorprone.annotations.**
