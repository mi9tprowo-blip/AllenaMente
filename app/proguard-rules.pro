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

# --- AllenaMente ---
# Firestore maps documents onto these classes via reflection (toObject / toObjects).
-keepclassmembers class com.example.data.model.** {
    public <init>(...);
    public *** get*();
    public *** is*();
}
-keep class com.example.data.model.UserProfile { *; }
-keep class com.example.data.model.TrainingSession { *; }
-keep class com.example.data.model.DailyStat { *; }
-keep class com.example.data.model.UserBadge { *; }
-keep class com.example.data.model.UserFeedback { *; }
-keepattributes Signature, *Annotation*, InnerClasses, EnclosingMethod
# WorkManager instantiates workers reflectively by class name.
-keep class * extends androidx.work.ListenableWorker { public <init>(android.content.Context, androidx.work.WorkerParameters); }
