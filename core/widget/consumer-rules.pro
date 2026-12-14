# Keep Glance widget classes and Hilt entry points used by remote views.
-keep class ru.school.schedule.widget.** { *; }
-keep class androidx.glance.** { *; }
-dontwarn androidx.glance.**

# kotlinx.serialization used by widget profile storage.
-keepattributes *Annotation*, InnerClasses
-keepclassmembers class **$$serializer { *; }
-keepclasseswithmembers class * {
    public static ** serializer(...);
}
-keep @kotlinx.serialization.Serializable class * { *; }
