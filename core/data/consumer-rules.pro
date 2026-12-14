# Room entities and DAOs are reflected over by the generated implementation.
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Entity class * { *; }
-keep class ru.school.schedule.data.db.** { *; }
