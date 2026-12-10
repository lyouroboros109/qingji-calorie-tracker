# Keep kotlinx.serialization serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.jlsw.calorietracker.**$$serializer { *; }
-keepclassmembers class com.jlsw.calorietracker.** {
    *** Companion;
}
-keepclasseswithmembers class com.jlsw.calorietracker.** {
    kotlinx.serialization.KSerializer serializer(...);
}
