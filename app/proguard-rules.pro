# Keep Room entities & Kotlinx Serialization models
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-keep class com.nexa.app.data.db.** { *; }
-keep class com.nexa.app.data.json.** { *; }
