# RvFramework

车机（IVI）Android 中间件库 — 封装串口通信、MCU 交互、Flutter 桥接、事件总线等核心能力，向上层 Flutter 混合应用提供统一 API。

---

## 项目架构

```
com.rv.framework
├── RvFramework.kt              ← 全局初始化入口
├── broadcast/                  ← 系统广播接收器（MCU 消息 → FlowBus 事件）
│   ├── BroadEventConst.kt      ← 广播常量定义
│   └── ZxwMcuBroadcast.kt      ← 掌讯 MCU 广播处理
├── cmd/                        ← 串口通信层
│   ├── base/
│   │   ├── Command.kt          ← 命令接口
│   │   └── BaseCommand.kt      ← 抽象基类（端口/波特率）
│   ├── ZxwSerialCommand.kt     ← 掌讯平台实现
│   ├── FytSerialCommand.kt     ← 方易通平台实现
│   ├── XTSerialCommand.kt      ← 讯族平台实现
│   ├── SerialPortManager.kt    ← 串口单例管理器
│   ├── DeviceCtrlManager.kt    ← 设备控制管理器
│   ├── DeviceCtrlInterface.kt  ← 设备控制接口（需外部实现）
│   └── EqualizerCtrlInterface.kt ← 均衡器控制接口（需外部实现）
├── flowbus/                    ← 事件总线（Kotlin SharedFlow）
│   ├── EventBusCore.kt         ← 核心 ViewModel
│   ├── PostEvent.kt            ← 发送事件扩展函数
│   ├── ObserveEvent.kt         ← 监听事件扩展函数
│   ├── EventUtils.kt           ← 事件工具（粘性/清除/计数）
│   ├── ApplicationScopeViewModelProvider.kt
│   └── event/                  ← 内置事件类
│       ├── ScreensaverEvent.kt
│       ├── ShowVolumeEvent.kt
│       ├── SysVolumeEvent.kt
│       ├── BleServerInfoEvent.kt
│       └── StartBleServerEvent.kt
├── manager/                    ← 业务管理器
│   ├── EqualizerManager.kt     ← 均衡器（Flutter EventChannel 双向通信）
│   ├── FlutterChannelManager.kt ← 音乐信息 Flutter 通道
│   └── MCUUpGradeManager.kt    ← MCU 固件升级协议
├── fyt/                        ← 方易通（FYT）平台适配
│   ├── car/                    ← CAN 总线数据模型
│   ├── ipc/                    ← IPC 进程间通信
│   ├── service/                ← 音乐服务
│   └── util/
├── em/                         ← 枚举
│   └── EqFieldMode.kt          ← 声场模式（前置/中置/后置/其他）
└── utils/                      ← 工具类
    ├── AppLogUtil.kt           ← 日志工具（自动 caller tag）
    ├── HexUtil.java            ← 十六进制转换
    ├── StringUtils.kt          ← 字符串工具
    ├── AppUtil.kt              ← 调试模式标识
    └── Utils.kt                ← 全局 Context 持有者
```

---

## 安装

```kotlin
dependencies {
    implementation("com.rv:framework:1.0.1")
}
```

### 必需的 Maven 仓库

```kotlin
// settings.gradle.kts
repositories {
    // GitHub Packages（rv_framework）
    maven {
        url = uri("https://maven.pkg.github.com/DS-Management/rv_framework_repo")
        credentials {
            username = project.findProperty("gpr.user") as String?
            password = project.findProperty("gpr.key") as String?
        }
    }
    // vioserial 串口库（你的私有 Maven）
    maven { url = uri("https://your-private-maven/repo") }
    // Flutter Engine（compileOnly，宿主 App 提供）
    maven { url = uri("https://storage.googleapis.com/download.flutter.io") }
}
```

> ⚠️ GitHub Packages 需要认证。在 `local.properties`（已 gitignore）中配置：
> ```properties
> gpr.user=你的GitHub用户名
> gpr.key=ghp_xxxxxxxxxxxxxxxxxxxx   # Token 需要 read:packages 权限
> ```

### 传递依赖

| 依赖 | 说明 | 消费者需处理 |
|---|---|---|
| `androidx.lifecycle:lifecycle-*:2.6.1` | ViewModel + LiveData | 自动传递 |
| `androidx.appcompat:appcompat:1.6.1` | AndroidX | 自动传递 |
| `androidx.core:core-ktx:1.10.1` | Kotlin 扩展 | 自动传递 |
| `com.google.android.material:material:1.10.0` | Material 组件 | 自动传递 |
| `com.simple.vioserial:vioserial:1.0.0` | 串口通信底层库 | 需私有 Maven |
| `io.flutter:flutter_embedding_debug` | Flutter Engine | **compileOnly**，宿主提供 |

---

## 快速开始

### 1. 初始化

```kotlin
class MyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // 必须第一行调用，否则后续所有 API 抛 IllegalStateException
        RvFramework.init(this, isDebug = BuildConfig.DEBUG)
    }
}
```

### 2. 事件总线（FlowBus）

基于 Kotlin `MutableSharedFlow`，事件类型以 `Class.name` 作为路由 key，支持生命周期感知和粘性事件。

**内置事件：**

| 事件类 | 用途 | 字段 |
|---|---|---|
| `ShowVolumeEvent` | 通知 UI 显示音量条 | 无 |
| `SysVolumeEvent` | 系统音量变化 | `vol: Int` |
| `ScreensaverEvent` | 屏保开关 | `isEnable: Boolean` |
| `BleServerInfoEvent` | 蓝牙服务信息 | `bleName: String` |
| `StartBleServerEvent` | 启动蓝牙服务 | 无 |

**发送事件：**

```kotlin
// App 全局范围事件
postEvent(ShowVolumeEvent())

// 延迟发送
postEvent(SysVolumeEvent(20), timeMillis = 500L)

// 限定作用域（Activity/Fragment 内部）
postEvent(scope = this, MyScopeEvent())
```

**监听事件：**

```kotlin
// 生命周期感知（自动在 minActiveState 以下取消订阅）
observeEvent<ShowVolumeEvent> {
    // 默认 Dispatchers.Main.immediate，STATE STARTED
    showVolumeBar()
}

// 自定义调度器 + 粘性事件
observeEvent<ScreensaverEvent>(
    dispatcher = Dispatchers.IO,
    isSticky = true         // 新订阅者收到最后一次值
) { event ->
    handleScreensaver(event.isEnable)
}

// 限定作用域
observeEvent<MyEvent>(scope = this) { /* Activity 内事件 */ }

// 无生命周期（需手动管理）
observeEvent<MyEvent>(coroutineScope = myScope) { /* ... */ }
```

**管理粘性事件：**

```kotlin
// 移除粘性事件（新观察者不再收到）
removeStickyEvent(ShowVolumeEvent::class.java)

// 清除缓存（实例保留，但 ReplayCache 清空）
clearStickyEvent(ScreensaverEvent::class.java)

// 查询订阅者数量
val count = getEventObserverCount(ShowVolumeEvent::class.java)
```

### 3. 自定义事件

```kotlin
// 定义事件类（包路径不限，class name 自动作为路由 key）
data class NavigationEvent(val destination: String, val params: Bundle? = null)

// 发送
postEvent(NavigationEvent("settings", bundle))

// 监听
observeEvent<NavigationEvent> { event ->
    navigateTo(event.destination, event.params)
}
```

### 4. 串口通信

```kotlin
// 选择平台实现
SerialPortManager.spm.init(ZxwSerialCommand())   // 掌讯
// SerialPortManager.spm.init(FytSerialCommand()) // 方易通
// SerialPortManager.spm.init(XTSerialCommand())  // 讯族

// 设置数据回调
SerialPortManager.spm.addOnDataReceivedCallBack(object : BaseCommand.DataHandler {
    override fun onDataReceived(comName: String?, buffer: ByteArray?, size: Int) {
        // 收到串口数据
    }
    override fun onDataSend(buffer: ByteArray?) {
        // 已发送数据
    }
    override fun onCanBusUpdateDataReceived(comName: String?, buffer: ByteArray?, size: Int) {
        // CAN 总线升级数据
    }
})

// 发送命令
val data = byteArrayOf(0x2E.toByte(), 0x01, 0x02)
SerialPortManager.spm.sendCmd(data)

// 调整串口延迟
SerialPortManager.spm.setSerialDelay(50)        // 自定义
SerialPortManager.spm.setSerialDelayDefault()   // 恢复默认

// 结束时释放
SerialPortManager.spm.exit()
```

### 5. 设备控制

```kotlin
// 实现设备控制接口
class MyDeviceCtrl : DeviceCtrlInterface {
    override fun sendSquareCtrl(keyValue: Int, action: Int) { /* 方控按键 */ }
    override fun getSwcBtKeys(): Array<IntArray> = arrayOf(intArrayOf(1, 2))
    override fun intAndroidDeviceType() = AndroidDevice.AndroidZXW
    override fun musicPrevious() { /* ... */ }
    override fun musicNext() { /* ... */ }
    override fun musicPlayPause() { /* ... */ }
}

// 注入
DeviceCtrlManager.dcm.init(MyDeviceCtrl())

// 使用
DeviceCtrlManager.dcm.musicNext()
DeviceCtrlManager.dcm.musicPlayPause()
DeviceCtrlManager.dcm.sendSquareCtrl(KEYCODE_MEDIA_PLAY, ACTION_DOWN)
```

### 6. Flutter 桥接

**均衡器通道：**

```kotlin
// 实现控制接口
class MyEqualizerCtrl : EqualizerCtrlInterface {
    override fun handleVolumeRequest(volume: Double) { /* 发送音量到 MCU */ }
    override fun handleEqParametersRequest(treble: Double?, mid: Double?, bass: Double?) { /* 发送 EQ 到 MCU */ }
    override fun handleModeRequest(mode: Int) { /* 发送模式到 MCU */ }
    override fun handleEqualizerInfo() { /* 从 MCU 读取 EQ 信息 */ }
}

// 初始化
EqualizerManager.init(MyEqualizerCtrl())
EqualizerManager.initEqualizerChannel(flutterEngine, context)

// 发送数据到 Flutter
EqualizerManager.sendEqualizerData(
    volume = 0.8, treble = 2.0, mid = 0.0, bass = -1.0, mode = "custom"
)
EqualizerManager.sendVolumeUpdate(0.5)
EqualizerManager.sendModeUpdate(EqFieldMode.FrontMode)

// 处理 Flutter 请求
EqualizerManager.handleVolumeRequest(0.6)
EqualizerManager.handleEqParametersRequest(treble = 1.0, mid = 0.0, bass = -2.0)
EqualizerManager.handleModeRequest(EqFieldMode.RearMode.code)
```

**声场模式：**

| 枚举 | code | 说明 |
|---|---|---|
| `EqFieldMode.OtherMode` | 0 | 其他 |
| `EqFieldMode.FrontMode` | 1 | 前置 |
| `EqFieldMode.CenterMode` | 2 | 中置 |
| `EqFieldMode.RearMode` | 3 | 后置 |

**音乐信息通道：**

```kotlin
FlutterChannelManager.eventChannelFunction(flutterEngine, context)
FlutterChannelManager.sendMusicInfo(
    totalMin = 240, curMin = 15,
    musicName = "Song Title", authorName = "Artist",
    state = true, album = "Album Name"
)
```

### 7. MCU 固件升级

```kotlin
val manager = mcuUpGradeManager {
    productId = 123
    file = File("/sdcard/mcu_firmware.bin")
    onUpGradeListener = object : MCUUpGradeManager.OnUpGradeListener {
        override fun onReady() { /* 文件加载完成 */ }
        override fun onStart() { /* 开始升级 */ }
        override fun onProgress(progress: Float) {
            // progress: 0f ~ 100f
            updateProgressBar(progress.toInt())
        }
        override fun onFinish(filePath: String) { /* 升级成功 */ }
        override fun onError(error: String) { /* 升级失败 */ }
    }
}

// 启动升级
manager.start()

// 接收 MCU 升级数据（在串口回调中调用）
manager.dispatchMCUUpGradeData(receivedBytes)

// 取消升级
manager.cancel()
```

---

## 平台适配

| 平台 | 标识 | BaseCommand 实现 | 默认串口 |
|---|---|---|---|
| 掌讯 ZXW | `AndroidDevice.AndroidZXW` | `ZxwSerialCommand` | `/dev/ttyS1` |
| 方易通 FYT | `AndroidDevice.AndroidFYT` | `FytSerialCommand` | `/dev/ttyS1` |
| 讯族 XT | `AndroidDevice.AndroidXT` | `XTSerialCommand` | `/dev/ttyS1` |

串口路径和波特率可在 `BaseCommand` 子类中覆盖：

```kotlin
class MySerialCommand : ZxwSerialCommand() {
    init {
        portStr = "/dev/ttyS4"          // 默认 /dev/ttyS1
    }
    companion object {
        init {
            ibaudRate = 38400           // 默认 115200
        }
    }
}
```

---

## ProGuard / R8

AAR 内置了 ProGuard 规则，会自动合并到消费者的混淆配置中，无需手动添加。

**保护范围：**
- FlowBus 事件类（class name 作为路由 key，不可混淆）
- EventBusCore ViewModel
- Kotlin `object` 单例（INSTANCE / Companion）
- 策略接口及实现（`DeviceCtrlInterface` / `EqualizerCtrlInterface` / `BaseCommand`）
- FYT 数据模型序列化
- MCU 升级管理器

---

## Flutter 版本兼容

`flutter_embedding_debug` 为 `compileOnly`，当前基于 **Flutter Engine 1.0.0-f73bfc45**。宿主 App 需确保 Flutter Engine 版本兼容。

如果不使用 `EqualizerManager` / `FlutterChannelManager`，可排除此依赖：

```kotlin
implementation("com.rv:framework:1.0.1") {
    exclude(group = "io.flutter")
}
```

---

## 发布新版本

```bash
# 1. 在 local.properties 中配置凭证（已 gitignore）:
#      gpr.user=你的GitHub用户名
#      gpr.key=ghp_xxxxxxxxxxxxxxxxxxxx    # Token 需要 write:packages 权限

# 2. 修改 gradle.properties:
#      artifactVersion=1.0.2

# 3. 发布
./gradlew :app:publish
```

> GitHub Packages 不允许覆盖已有版本。每次发布必须使用新版本号。

---

## 常见问题

### Q: 初始化报 `IllegalStateException`

```
RvFramework must be initialized before use. Call RvFramework.init(app, isDebug)
```

**解：** 确保 `Application.onCreate()` 第一行调用 `RvFramework.init(this, BuildConfig.DEBUG)`。

### Q: 串口发送报 `please init`

**解：** 需先调用 `SerialPortManager.spm.init(YourSerialCommand())`。

### Q: 事件收不到

**可能原因：**
1. 事件类型名不匹配 —— 确保 `postEvent<T>()` 和 `observeEvent<T>()` 使用完全相同的类型
2. 生命周期未达到 `minActiveState` —— 默认要求 `Lifecycle.State.STARTED`
3. 粘性事件的 ReplayCache 已被 `clearStickyEvent()` 清除

### Q: 混淆后事件失效

**解：** 检查 `proguard-rules.pro` 是否包含 AAR 的内置规则。如果消费者项目覆盖了规则，确保 `com.rv.framework.flowbus.event.**` 不被混淆。

---

## 技术栈

| 项目 | 说明 |
|---|---|
| Kotlin | 1.8.22 |
| AGP | 8.7.3 |
| compileSdk | 34 |
| minSdk | 21 |
| targetSdk | 34 |
| Coroutines | kotlinx-coroutines (SharedFlow) |
| Lifecycle | 2.6.1 (ViewModel + LiveData) |
| Flutter | compileOnly 1.0.0-f73bfc45 |
| vioserial | 1.0.0 (串口通信) |
