# 保留行号与源文件名，便于 release 日志/崩溃堆栈定位。
-keepattributes SourceFile,LineNumberTable,Signature,InnerClasses,EnclosingMethod,*Annotation*

# HiddenApiBypass 通过反射/内部机制访问隐藏 API，整体保留。
-dontwarn org.lsposed.hiddenapibypass.**
-keep class org.lsposed.hiddenapibypass.** { *; }

# 应用内调试日志/脱敏工具按类名直用，保守保留以防反射或名称依赖。
-keep class io.github.xinya28.Nh.debug.** { *; }

# WebView JS 桥（如后续加入 @JavascriptInterface）。
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# 保留原生方法名（JNI 约定）。
-keepclasseswithmembernames class * {
    native <methods>;
}
