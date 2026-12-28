# Retrofit + Kotlinx Serialization
-keepattributes Signature, InnerClasses, EnclosingMethod, *Annotation*
-dontwarn kotlinx.serialization.**
-keep,includedescriptorclasses class com.evenro.eventbooking.**$$serializer { *; }
-keepclassmembers class com.evenro.eventbooking.** {
    *** Companion;
}
-keepclasseswithmembers class com.evenro.eventbooking.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
