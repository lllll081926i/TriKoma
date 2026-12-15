# NClientV4 R8 规则
#
# 说明：本规则集只保留运行期反射、序列化与资源收缩必须保留的符号，
# 其余代码交给 R8 裁剪与混淆。任何新增的反射入口都必须在此处补充，
# 否则 Release 包会在运行时抛出 ClassNotFoundException 或字段解析失败。

# ===== 通用 =====
# 保留行号，便于从 Release 崩溃栈还原到源码位置
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
# kotlinx.serialization 依赖注解与内部类元数据；InnerClasses 必须与 EnclosingMethod 同时保留
-keepattributes *Annotation*, InnerClasses, EnclosingMethod, Signature, Exceptions

# 三方库缺失类只告警不阻断构建
-ignorewarnings
-dontwarn androidx.window.extensions.**
-dontwarn androidx.window.sidecar.**

# ===== 日志剥离 =====
-assumenosideeffects class com.trikoma.app.utility.LogUtility {
    public static void d(...);
    public static void i(...);
    public static void w(...);
    public static void e(...);
}

# ===== Glide =====
-keep public class * implements com.bumptech.glide.module.GlideModule
-keep public class * extends com.bumptech.glide.module.AppGlideModule
-keep public enum com.bumptech.glide.load.ImageHeaderParser$** {
  **[] $VALUES;
  public *;
}
-dontwarn com.bumptech.glide.load.resource.bitmap.VideoDecoder

# ===== WorkManager =====
# WorkManager 按类名反射实例化 Worker，类名不能被混淆
-keep class * extends androidx.work.ListenableWorker {
    <init>(...);
}

# ===== Parcelable =====
# CREATOR 字段由系统反射读取
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}

# ===== 枚举 =====
# values() / valueOf() 可能被反射调用
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# ===== WebView JS 桥 =====
# 登录页 Turnstile 通过 addJavascriptInterface 注入，方法名不可混淆
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}

# ===== kotlinx.serialization =====
# Navigation 3 的路由键使用 @Serializable，反序列化依赖生成的 serializer 与 Companion
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.trikoma.app.ui.navigation.**$$serializer { *; }
-keepclassmembers class com.trikoma.app.ui.navigation.** {
    *** Companion;
}
-keepclasseswithmembers class com.trikoma.app.ui.navigation.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.trikoma.app.sources.**$$serializer { *; }
-keepclassmembers class com.trikoma.app.sources.** {
    *** Companion;
}
-keepclasseswithmembers class com.trikoma.app.sources.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# ===== Jsoup =====
-dontwarn org.jsoup.**
-keeppackagenames org.jsoup.nodes
