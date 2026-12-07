# Keep Kotlinx Serialization models
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class de.beatzofmelody.controlcenter.data.model.**$$serializer { *; }
-keepclassmembers class de.beatzofmelody.controlcenter.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class de.beatzofmelody.controlcenter.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# OkHttp optional platform integrations
-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
-dontwarn org.openjsse.**
