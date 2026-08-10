# kotlinx.serialization: keep generated serializers for our DTOs so R8
# doesn't strip the reflection-free serializer classes it generates.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class co.ke.emun.**$$serializer {
    *** INSTANCE;
}
