# Keep Room entities & generated implementations
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }

# Keep Kotlin coroutines metadata
-dontwarn kotlinx.coroutines.**

# Keep DataStore preferences
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}

# Keep domain models serialized/used via reflection if any
-keep class com.gamebooster.app.domain.model.** { *; }
