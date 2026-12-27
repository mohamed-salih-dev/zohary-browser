# Zohary release rules.
#
# Optimisation is on (R8 full mode) because it is what actually removes code; obfuscation stays
# off so a stack trace from his phone still reads like the code we shipped. The libraries that
# reach for classes by name at runtime keep everything they need.
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Obfuscation is on: the app's own classes are renamed, so a repackaged build cannot be rebuilt
# by reading the names out of the dex. Only what is reached by name at runtime is kept.
-keep class com.mohamed.salih.zoharybrowser.ZoharyApplication { *; }
-keep class com.mohamed.salih.zoharybrowser.MainActivity { *; }
-keep class com.mohamed.salih.zoharybrowser.core.Integrity { *; }

# Unity Ads: reflection inside the SDK and its protobuf/cronet dependencies
-keep class com.unity3d.** { *; }
-keep class com.google.protobuf.** { *; }
-dontwarn com.unity3d.**

# Coil, OkHttp and coroutines all resolve types at runtime
-keep class coil.** { *; }
-keep class okhttp3.** { *; }
-keep class okio.** { *; }
-dontwarn coil.**
-dontwarn okhttp3.**
-dontwarn okio.**

# WebView JavaScript bridges and Compose reflection
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keep class androidx.compose.runtime.** { *; }

-dontwarn org.jetbrains.annotations.**
-dontwarn kotlinx.coroutines.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
