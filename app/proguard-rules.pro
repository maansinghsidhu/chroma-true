# R8 keep rules for ChromaTrue
-keepattributes Signature,InnerClasses,EnclosingMethod,RuntimeVisibleAnnotations,AnnotationDefault

-dontwarn kotlin.annotations.jvm.**
-dontwarn kotlinx.coroutines.debug.**
-dontwarn kotlinx.serialization.**
-dontwarn com.google.errorprone.annotations.**
-dontwarn javax.annotation.**
-dontwarn org.codehaus.mojo.animal_sniffer.**
-dontwarn javax.lang.model.**
-dontwarn com.google.auto.value.**
-dontwarn autovalue.shaded.**
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**
-dontwarn com.android.billingclient.**

# Preserve kotlinx-serialization payloads for offline JSON backup/restore
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class io.appfactory.chromatruelab.domain.export.** { *; }
-keep,includedescriptorclasses class io.appfactory.chromatruelab.domain.model.** { *; }

# Room Database & Glance AppWidget
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver {
    <init>();
}

# Preserve Credential Manager + Google Identity reflection targets in Play release builds
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }
