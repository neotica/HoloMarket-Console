# Kotlin serialization
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-dontnote kotlinx.serialization.**
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-keep,includedescriptorclasses class id.neotica.neostore.admin.domain.model.**$$serializer { *; }
-keepclassmembers class id.neotica.neostore.admin.domain.model.** {
    *** Companion;
}
-keepclasseswithmembers class id.neotica.neostore.admin.domain.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# App models / config / DI
-keep class id.neotica.neostore.admin.config.** { *; }
-keep class id.neotica.neostore.admin.di.** { *; }
-keep class id.neotica.toast.** { *; }

# Koin
-keep class org.koin.** { *; }

# Ktor
-keep class io.ktor.** { *; }
-dontwarn io.ktor.**

# Coil
-keep class coil3.** { *; }
-dontwarn coil3.**

# APK parser
-keep class net.dongliu.apk.parser.** { *; }
-dontwarn net.dongliu.**

# Jsoup
-keep class org.jsoup.** { *; }

# Optional logging / TLS providers referenced by dependencies
-dontwarn org.slf4j.**
-dontwarn ch.qos.logback.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
