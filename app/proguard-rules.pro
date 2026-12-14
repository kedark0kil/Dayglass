# Keep kotlinx.serialization classes
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.SerializationKt
-keep,includedescriptorclasses class com.dayglass.app.data.backup.**$$serializer { *; }
-keepclassmembers class com.dayglass.app.data.backup.** {
    *** Companion;
}
-keepclasseswithmembers class com.dayglass.app.data.backup.** {
    kotlinx.serialization.KSerializer serializer(...);
}
