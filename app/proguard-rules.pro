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

# ML Kit, Play services, CameraX and Firebase ship their own consumer keep rules, and
# ZXing needs none. Do not add package-wide "-keep class x.** { *; }" rules: they stop
# R8 from shrinking, optimizing and obfuscating (Play Console "DEX code optimization").

# NativeShim's JNI symbol (native_shim.cpp) depends on the class and method names.
-keep class com.qrgenie.app.NativeShim { native <methods>; }

# Move obfuscated classes into the root package for a smaller DEX.
-repackageclasses
