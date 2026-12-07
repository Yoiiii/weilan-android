# Weilan ProGuard / R8 rules
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod

# kotlinx.serialization (FeedCacheRepository & PreferencesRepository)
-keepattributes RuntimeVisibleAnnotations, AnnotationDefault
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.weilan.app.data.**$$serializer { *; }
-keepclassmembers class com.weilan.app.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.weilan.app.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
