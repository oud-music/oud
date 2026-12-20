# Preserve retrace and source-context metadata. Libraries provide their own
# consumer rules; app code is referenced directly or rooted by the manifest.
-keepattributes SourceFile,LineNumberTable

# Keep real class and method names so user-submitted crash reports are readable
# without the private R8 mapping. Shrinking and optimization stay enabled.
-dontobfuscate

# Ktor's optional IntelliJ debugger detector references desktop-only JMX APIs.
-dontwarn java.lang.management.ManagementFactory
-dontwarn java.lang.management.RuntimeMXBean

# Ktor 3.6.0's unused named-module loader and receive(KClass) overload.
# Keep this list narrow so new reflection helper classes fail the release build.
-dontwarn kotlin.reflect.full.KCallables
-dontwarn kotlin.reflect.full.KClasses
-dontwarn kotlin.reflect.full.KClassifiers
-dontwarn kotlin.reflect.jvm.ReflectJvmMapping

# ScrobbleManager uses coroutine lambdas that R8 may strip as unreachable.
-keep class com.metrolist.shared.scrobble.ScrobbleManager$** { *; }

# PrivilegedInstaller reaches Shizuku's private newProcess through reflection.
-keepclassmembers class rikka.shizuku.Shizuku {
    private static rikka.shizuku.ShizukuRemoteProcess newProcess(java.lang.String[], java.lang.String[], java.lang.String);
}

# Oud: the diagnostics are the only eyes on a release build. A startup number or
# a crash reaches us only if these survive shrinking whole, and only if a built
# APK can still be checked for them by name.
-keep class com.metrolist.android.StartupTrace { *; }
-keep class com.metrolist.android.utils.CrashHandler { *; }
-keep class com.metrolist.android.utils.CrashLogUploader { *; }
-keep class com.metrolist.android.ui.screens.CrashActivity { *; }
-keep class com.metrolist.shared.crash.** { *; }
-keep class com.metrolist.shared.youtube.playback.PlaybackEventLog { *; }
-keep class com.metrolist.shared.youtube.playback.PlaybackEventLog$* { *; }

# Oud lab: the phone library is one object with static members, so R8 merges it away and a built
# APK can no longer be checked for it by name.
-keep class com.metrolist.android.local.PhoneMusicLibrary { *; }
