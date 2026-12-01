# R8 keep rules for ChromaTrue
-dontwarn kotlin.annotations.jvm.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
-dontwarn javax.lang.model.**
-dontwarn com.google.auto.value.**
-dontwarn autovalue.shaded.**

# Preserve kotlinx-serialization payloads for offline JSON backup/restore
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class io.appfactory.chromatruelab.domain.export.** { *; }
-keep,includedescriptorclasses class io.appfactory.chromatruelab.domain.model.** { *; }
