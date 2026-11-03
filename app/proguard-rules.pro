# Reglas ProGuard / R8 para EdgeBar Pro (Ofuscación y protección contra ingeniería inversa)
-keep class com.jok3r.edgebar.MainActivity { *; }
-keep class com.jok3r.edgebar.service.** { *; }
-keepnames class com.jok3r.edgebar.**

# Mantener metadatos de Kotlin Coroutines y Compose
-dontwarn kotlinx.coroutines.**
-keepattributes *Annotation*,InnerClasses,EnclosingMethod,Signature
