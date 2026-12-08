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

-keep public class com.itextpdf.**

# iTextPDF - ignore missing optional dependencies
-dontwarn aQute.bnd.annotation.spi.**
-dontwarn com.itextpdf.bouncycastle.**
-dontwarn com.itextpdf.bouncycastlefips.**
-dontwarn com.itextpdf.eutrustedlistsresources.**
-dontwarn sharpen.config.**

# Woodstox XML - ignore missing javax.xml.stream classes (not available on Android)
-dontwarn javax.xml.stream.**
-dontwarn org.codehaus.stax2.**
-dontwarn com.ctc.wstx.**

# Tink (pulled in by androidx.security EncryptedSharedPreferences) references
# ErrorProne annotations that are compile-time only and absent at runtime.
-dontwarn com.google.errorprone.annotations.**

# WorkManager + Room: the auto-backup feature pulls in androidx.work, which
# boots via androidx.startup.InitializationProvider and reflects on its
# Room-generated WorkDatabase_Impl class. Under R8 the no-arg <init> gets
# stripped / renamed and the ContentProvider install crashes before the
# first Activity. Keep every Room-generated *_Impl ctor + the WorkManager
# impl package so the reflective lookups succeed.
-keep class * extends androidx.room.RoomDatabase
-keep class **_Impl { <init>(); }
-keep class androidx.work.impl.** { *; }
-keep class androidx.work.impl.model.** { *; }