# Keep Room database entities, DAOs, and generated implementations
-keep class com.voicetaskbreakdown.app.data.local.** { *; }
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Keep domain models & enums used via valueOf()
-keepclassmembers enum com.voicetaskbreakdown.app.domain.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclassmembers enum com.voicetaskbreakdown.app.ui.theme.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
