# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Preserve source file and line numbers for readable stack traces.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# WebView @JavascriptInterface bridge (e.g., RobotCatAvatarView 3D avatar bridge).
-keepattributes JavascriptInterface
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keepclassmembers class com.example.ui.components.RobotCatAvatarViewKt$** {
    @android.webkit.JavascriptInterface <methods>;
    <methods>;
}

# Moshi codegen adapters & @JsonClass models (SettingsBackupCodec).
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep @com.squareup.moshi.JsonClass class * { *; }
-keep class com.example.data.*JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
}

# Keep Firestore models & @Keep-annotated classes/members.
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Android system services declared in AndroidManifest.xml.
-keep public class com.example.device.AndeeAccessibilityService { *; }
-keep public class com.example.device.AndeeNotificationListener { *; }

# Shizuku UserService & AIDL contract for Virtual Display (Layar Latar Belakang).
-keep class com.example.device.vscreen.IAsuShellService { *; }
-keep class com.example.device.vscreen.IAsuShellService$* { *; }
-keep class com.example.device.vscreen.AsuShellUserService {
    public <init>(...);
    *;
}
-keep class rikka.shizuku.** { *; }

