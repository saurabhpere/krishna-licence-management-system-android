# Keep models for Moshi/Retrofit
-keep class com.krishna.licence.domain.model.** { *; }
-keep class com.krishna.licence.data.remote.** { *; }

# Keep security classes
-keep class com.krishna.licence.security.** { *; }

# Keep native secrets class
-keep class com.krishna.licence.security.NativeSecrets { *; }
-keepclassmembers class com.krishna.licence.security.NativeSecrets {
    native <methods>;
}

# Keep Hilt classes
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }

# Keep Retrofit and OkHttp
-keep class retrofit2.** { *; }
-keep class okhttp3.** { *; }
-keep class okio.** { *; }

# Keep Moshi
-keep class com.squareup.moshi.** { *; }

# Keep Compose
-keep class androidx.compose.** { *; }

# Obfuscate everything else
-keep class com.krishna.licence.MainActivity { *; }
-keep class com.krishna.licence.KrishnaApp { *; }

# Remove debug information
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int i(...);
    public static int w(...);
    public static int d(...);
    public static int e(...);
}

# Remove debug logs in release builds
-assumenosideeffects class com.krishna.licence.security.SecureLogger {
    public static void d(...);
    public static void v(...);
}

# Keep native methods
-keepclasseswithmembernames class * {
    native <methods>;
}

# Keep enums
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep Parcelable
-keep class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}

# Keep Serializable
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

# Remove unused code
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn kotlin.**
-dontwarn kotlinx.**

# Tink/Google Crypto library rules
-dontwarn com.google.errorprone.annotations.**
-keep class com.google.crypto.tink.** { *; }
-keep class com.google.errorprone.annotations.** { *; }
-dontwarn com.google.crypto.tink.**

# Android Security Crypto
-keep class androidx.security.crypto.** { *; }
-dontwarn androidx.security.crypto.**

# Keep signature-related classes
-keep class android.content.pm.Signature { *; }
-keep class android.content.pm.SigningInfo { *; }
-keep class android.content.pm.PackageInfo { *; }
-keep class android.content.pm.PackageManager { *; }
-dontwarn android.content.pm.**

