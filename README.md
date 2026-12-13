# Xbox Overlay — Android ARM64 starter

这是第一阶段源码工程（v0.1.0），目标为 Android 8.0+ / arm64-v8a。工程包含：
- Android 原生手柄设备枚举
- 前台测试 Activity 接收 KeyEvent / MotionEvent
- LT/RT、双摇杆轴值读取的基础实现
- 不可触摸悬浮窗样例（FLAG_NOT_TOUCHABLE）

## 重要限制（请先阅读）
Android 普通第三方应用没有公开 API 可在另一个应用获得焦点时全局监听 Xbox 手柄输入。
手柄按键/摇杆事件通常只分发给当前焦点窗口。因此本 MVP 的悬浮窗能显示，但输入更新目前只在本测试应用接收事件时工作；切换到游戏后不能保证继续读取。
若要在任意游戏上全局显示，通常需要系统级/厂商特权输入监视接口，普通 APK 无法合法依赖该能力。不要把无障碍服务描述为通用游戏手柄监听方案。

## 构建
使用 Android Studio（JDK 17、Android SDK 35）打开项目并构建 APK。
命令行：`gradle assembleDebug`
APK 输出：`app/build/outputs/apk/debug/app-debug.apk`

当前工程尚未在 Lenovo TB-J706F 实机编译/验证。不同 Xbox 手柄固件、蓝牙/USB 协议的轴映射可能不同，需要实测校准。
