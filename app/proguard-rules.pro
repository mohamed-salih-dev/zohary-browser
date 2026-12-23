# Zohary release rules: shrink only. No optimization or obfuscation passes, so a
# build that cannot be run on a device here stays close to the code we tested.
-dontoptimize
-dontobfuscate
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class com.mohamed.salih.zohary.** { *; }
-dontwarn org.jetbrains.annotations.**
-dontwarn kotlinx.coroutines.**
-dontwarn javax.annotation.**
-dontwarn coil.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**
