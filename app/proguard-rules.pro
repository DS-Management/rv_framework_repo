# =============================================================================
# RvFramework ProGuard Rules
# =============================================================================

# ---- 通用属性保留 ----
-keepattributes SourceFile,LineNumberTable,*Annotation*,EnclosingMethod,Signature,Exceptions,InnerClasses

# ---- RvFramework 初始化入口 ----
-keep class com.rv.framework.RvFramework {
    public *;
}

# =============================================================================
# FlowBus 事件总线保护
# 事件路由依赖 T::class.java.name，类名混淆会导致事件匹配失败
# =============================================================================

# 保留所有事件类及其成员（FlowBus 通过 class name 路由）
-keep class com.rv.framework.flowbus.event.** { *; }

# 保留 EventBusCore（ViewModel，通过 ViewModelProvider 反射获取）
-keep class com.rv.framework.flowbus.EventBusCore { *; }

# 保留 ApplicationScopeViewModelProvider
-keep class com.rv.framework.flowbus.ApplicationScopeViewModelProvider { *; }

# 保留 observeEvent / postEvent 扩展函数所在的类
-keep class com.rv.framework.flowbus.ObserveEventKt { *; }
-keep class com.rv.framework.flowbus.PostEventKt { *; }
-keep class com.rv.framework.flowbus.EventUtilsKt { *; }

# =============================================================================
# 策略接口 + 实现（可能通过反射/SPI 加载）
# =============================================================================
-keep interface com.rv.framework.cmd.DeviceCtrlInterface { *; }
-keep interface com.rv.framework.cmd.EqualizerCtrlInterface { *; }
-keep class com.rv.framework.cmd.base.BaseCommand { *; }
-keep class com.rv.framework.cmd.base.Command { *; }
-keep class com.rv.framework.cmd.base.BaseCommand$DataHandler { *; }

# =============================================================================
# 单例对象（Kotlin object）
# =============================================================================
-keep class com.rv.framework.manager.EqualizerManager {
    public *;
}
-keep class com.rv.framework.manager.FlutterChannelManager {
    public *;
}
-keep class com.rv.framework.cmd.DeviceCtrlManager {
    public *;
}
-keep class com.rv.framework.cmd.SerialPortManager {
    public *;
}
-keep class com.rv.framework.utils.AppLogUtil {
    public *;
}

# =============================================================================
# 通用 Kotlin 保护
# =============================================================================
# 保留 Kotlin object 的 INSTANCE 字段
-keepclassmembers class ** {
    public static final *** INSTANCE;
}

# 保留 Companion 对象
-keepclassmembers class ** {
    public static final *** Companion;
}

# 保留 data class 的 componentN / copy / toString 方法
-keepclassmembers class com.rv.framework.** {
    *** component*();
    *** copy*(...);
}

# =============================================================================
# Android 组件
# =============================================================================
-keep class com.rv.framework.broadcast.ZxwMcuBroadcast { *; }
-keep class com.rv.framework.fyt.service.FytMusicService { *; }

# =============================================================================
# 序列化 / Parcelable（FYt 数据模型）
# =============================================================================
-keep class com.rv.framework.fyt.car.** { *; }
-keep class com.rv.framework.fyt.ipc.data.** { *; }
-keep class com.rv.framework.fyt.ipc.** { *; }

# =============================================================================
# MCU 升级管理器
# =============================================================================
-keep class com.rv.framework.manager.MCUUpGradeManager { *; }
-keep class com.rv.framework.manager.MCUUpGradeManager$OnUpGradeListener { *; }

# =============================================================================
# vioserial 底层库
# =============================================================================
-dontwarn com.vi.vioserial.**
-keep class com.vi.vioserial.** { *; }

# =============================================================================
# autolib.jar（如果内部用反射/SPI）
# =============================================================================
-dontwarn autolib.**
