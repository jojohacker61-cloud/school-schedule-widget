# Room
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Entity class * { *; }
-keep class androidx.room.RoomDatabase { *; }

# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class **$$serializer { *; }
-keepclasseswithmembers class * {
    public static ** serializer(...);
}
-keep @kotlinx.serialization.Serializable class * { *; }

# Hilt
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager$FragmentContextWrapper { *; }
-dontwarn dagger.hilt.**

# Glance / AppWidget remote views
-keep class androidx.glance.** { *; }
-dontwarn androidx.glance.**
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }

# WorkManager создаёт InputMerger и Worker по имени через рефлексию.
# В release R8 удалял конструктор OverwritingInputMerger, из-за чего
# Glance SessionWorker падал с «Could not create Input Merger» ещё до запуска,
# и виджет навсегда оставался на initialLayout («Загрузка расписания…»).
-keep class * extends androidx.work.InputMerger { <init>(); }
-keep class * extends androidx.work.ListenableWorker { <init>(...); }

# Keep widget entry point and generated Hilt modules used from Gradle-instantiated receivers.
-keep class ru.school.schedule.widget.** { *; }

# Keep enum values referenced through kotlinx.serialization.
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
