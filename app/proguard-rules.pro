# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile


# =====================================================================
# Retrofit 2.11 (https://square.github.io/retrofit/)
# Retrofit relies on annotations, generic signatures and reflection to
# build and decode HTTP calls. Without these, R8 can strip the info
# needed to construct requests / parse generic response types
# (Call<ApiResponse<T>>) and release builds fail at runtime.
# =====================================================================
-keepattributes Signature, RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations, AnnotationDefault, Exceptions

# Keep Retrofit service method annotations/parameters so the interface can
# still be proxied and requests built correctly.
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations

# Keep the ApiService interface itself (Retrofit annotations on its methods
# must survive so retrofit2.Retrofit#create(...) can build the dynamic proxy).
-keep,allowobfuscation interface com.wallet.wandroid.network.ApiService

# Retrofit does reflection on generic parameters. InnerClasses is required
# to use Signature and Exceptions annotations during those operations.
-keepattributes InnerClasses
-dontwarn org.codehaus.mojo.animal_sniffer.*
-dontwarn javax.annotation.**
-dontwarn kotlin.Unit
-dontwarn retrofit2.KotlinExtensions
-dontwarn retrofit2.KotlinExtensions$*
# With R8 full mode, it sees no subtypes of Retrofit interfaces since they are
# only created with a Proxy instance.
-if interface * { @retrofit2.http.* <methods>; }
-keep,allowobfuscation interface <1>
# Keep inherited services.
-if interface * { @retrofit2.http.* <methods>; }
-keep,allowobfuscation interface * extends <1>
# Keep generic signature of Call, Response (R8 full mode strips signatures
# from non-kept items).
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response


# =====================================================================
# OkHttp / Okio (transitive deps of Retrofit + the logging-interceptor)
# Standard rules published by Square; platform-specific classes referenced
# by OkHttp/Okio are not present on Android and are safe to ignore.
# =====================================================================
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase
-keepclassmembers class okhttp3.internal.publicsuffix.PublicSuffixDatabase { *; }


# =====================================================================
# Gson (via converter-gson) + this app's network DTOs
# Gson uses reflection to read/write fields by name (including any
# @SerializedName-annotated field) and needs generic signatures to
# deserialize generic types like ApiResponse<List<WalletDto>>.
# =====================================================================
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn sun.misc.**
-keep class com.google.gson.** { *; }
-keep class * extends com.google.gson.TypeAdapter
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer

# Keep generic signatures / fields of classes serialized or deserialized via Gson.
-keep class com.google.gson.reflect.TypeToken { *; }
-keep class * extends com.google.gson.reflect.TypeToken

# --- App request/response DTOs (com.wallet.wandroid.network) ---
# These classes are populated by Gson reflection from raw JSON field names
# (registration/login, wallet, transactions, cards, PayPal, KYC, Safetix RET).
# Field names and @SerializedName mappings must not be renamed or removed
# by R8, or deserialization will silently return null/empty fields.
-keep class com.wallet.wandroid.network.** { *; }
-keepclassmembers class com.wallet.wandroid.network.** {
    <fields>;
}
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}


# =====================================================================
# Hilt / Dagger 2.51
# The Hilt Gradle plugin ships its own consumer ProGuard rules for the
# generated components, so this is mostly a safety net for annotated
# classes that R8 might otherwise treat as unused entry points.
# =====================================================================
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.HiltAndroidApp
-keep @dagger.hilt.android.HiltAndroidApp class * { *; }
-keep @dagger.hilt.android.AndroidEntryPoint class * { *; }
-keep @androidx.hilt.work.HiltWorker class * { *; }
-keepclasseswithmembers class * {
    @dagger.hilt.android.lifecycle.HiltViewModel <init>(...);
}
-dontwarn dagger.hilt.**


# =====================================================================
# ML Kit text-recognition 16.0.1 (on-device OCR for card scanning)
# ML Kit loads model/vision classes reflectively and dynamically via
# Play Services; stripping unreferenced-looking classes breaks OCR init.
# =====================================================================
-keep class com.google.mlkit.** { *; }
-dontwarn com.google.mlkit.**
-keep class com.google.android.gms.internal.mlkit_vision_text_bundled_common.** { *; }
-dontwarn com.google.android.gms.internal.mlkit_vision_text_bundled_common.**


# =====================================================================
# ZXing (core) + ZXing Android Embedded (QR generation / scanning)
# =====================================================================
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**
-keep class com.journeyapps.** { *; }
-dontwarn com.journeyapps.**

# =====================================================================
# Swapped.com WebView JavaScript Bridge (@JavascriptInterface)
# =====================================================================
-keepattributes JavascriptInterface
-keepclassmembers class com.wallet.wandroid.ui.swapped.SwappedActivity$SwappedJsBridge {
    @android.webkit.JavascriptInterface <methods>;
}
