# Pitto – reguły R8/ProGuard.
# Minifikacja jest wyłączona w build.gradle.kts, ale plik trzymamy,
# żeby włączenie shrinkingu w przyszłości nie wymagało zmian w strukturze projektu.

-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**

# Modele serializowane przez kotlinx.serialization
-keepclassmembers class app.pitto.data.** {
    *** Companion;
}
-keepclasseswithmembers class app.pitto.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Retrofit / OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn retrofit2.**
-keepattributes Signature, Exceptions
