# LSPosed creates the entry class by the name in assets/xposed_init.
-keep class com.gtpanel.module.hook.HookEntry { *; }
-keep class * implements de.robv.android.xposed.IXposedHookLoadPackage { *; }

# Provided by LSPosed at runtime, so not in the APK.
-dontwarn de.robv.android.xposed.**

# Started by the system from its name in the manifest. aapt2 keeps activities the same way.
-keep class com.gtpanel.module.provider.PanelProvider { <init>(); }

# Keep renamed classes in our own package: short names such as a.a could clash with
# classes of the framework, whose class loader is asked first.
-repackageclasses com.gtpanel.module

# Line numbers for stack traces in the LSPosed log. Decode them with mapping.txt.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
