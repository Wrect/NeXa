# Keep Room entities, DAOs, and generated database classes
-keep class com.nexa.app.data.db.** { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase { *; }

# Keep Kotlinx Serialization models & generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.nexa.app.data.json.**$$serializer { *; }
-keepclassmembers class com.nexa.app.data.json.** { *** Companion; }
-keep,includedescriptorclasses class com.nexa.app.security.**$$serializer { *; }
-keepclassmembers class com.nexa.app.security.** { *** Companion; }
-keep class com.nexa.app.domain.** { *; }
