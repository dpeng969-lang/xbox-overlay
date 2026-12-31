# Xbox Overlay

面向 Android 的 Xbox 手柄输入可视化与调试工具。  
把真实手柄的按键、摇杆、扳机状态实时画在屏幕上的虚拟手柄里，并支持悬浮窗显示与 Shizuku 高级调试模式。

- 包名：`org.qianqiu.xboxoverlay`
- 最低支持：Android 8.0（API 26）
- 主要验证设备：联想小新 Pad Pro（Android 12）+ 飞智冰原狼 2 手柄

## 功能

### 手柄输入识别
- 按键：A / B / X / Y / LB / RB / L3 / R3 / View / Menu / 十字键四向
- 摇杆：左摇杆 X/Y、右摇杆 X/Y，含死区与归一化
- 扳机：LT / RT 连续模拟值（0% ~ 100%）
- 多手柄时可在首页下拉选择目标设备，断连自动更新状态

### 虚拟手柄界面
- 首页的实时手柄预览，按键按下高亮、摇杆圆点跟随、扳机百分比显示
- 适配 飞智冰原狼 2 等 Xbox 布局手柄

### 悬浮窗
- 开关悬浮窗、拖动、双指缩放、透明度调节、位置记忆
- 完整 / 精简两种模式
- 触摸穿透模式（穿透后无法拖动，可在「浮窗」页切换）
- 注意：Android 12 起，遮挡不透明度超过 0.8 的悬浮窗会拦截下层应用触摸，因此透明度上限锁定为 80%

### 运行模式
- **普通模式**：使用 Android 常规权限，仅在本应用获得焦点时读取手柄，这是系统限制，不是 bug
- **Shizuku 高级调试模式**：在用户明确授权后，通过 Shizuku 以 shell 身份**只读** `/dev/input/event*`，可在其他应用 / 游戏处于前台时继续显示手柄状态
  - 只做读取，不做注入、不修改游戏、不绕过游戏安全机制
  - 若设备限制 shell 读取输入节点，会自动失败并回退普通模式
  - Shizuku 服务在设备重启后需要重新启动（无线调试 / root 方式启动）

### 调试面板
- Shizuku 状态（未安装 / 未运行 / 等待授权 / 已授权 / 异常等）
- 输入设备列表、设备名 / ID / sources / vendor / product
- 实时轴数据、事件日志（可清空）
- 读取 `/dev/input`（需 Shizuku）

### 关于页
- 官网、Telegram 频道、反馈邮箱、项目地址，均可点击跳转
- 检测到 Telegram（含第三方客户端如 Nekogram）时跳转 App，否则打开网页

## 使用

1. 安装 APK，连接 Xbox 手柄（蓝牙 / 有线）
2. 打开 **Xbox Overlay**，首页应显示「已连接：手柄名」与手柄预览
3. 在「浮窗」页开启悬浮窗，按提示授予「显示在其他应用上层」权限
4. 想在其他应用前台时继续显示：
   - 安装并启动 Shizuku
   - 在「调试」页授权并开启高级监听
   - 若没有 Shizuku，普通模式仍可正常使用

## 权限说明
- `SYSTEM_ALERT_WINDOW`：显示悬浮窗
- `FOREGROUND_SERVICE`：悬浮窗前台服务
- `moe.shizuku.manager.permission.API_V23`：Shizuku 授权与用户服务
- Shizuku Provider：用于接收 Shizuku 的 Binder

## 构建

- Kotlin `2.0.21`
- Android Gradle Plugin `8.7.3` / Gradle `8.9`
- JDK `17`
- compileSdk `35`，minSdk `26`，targetSdk `32`

GitHub Actions 工作流：`.github/workflows/android.yml`  
推送到 `main` 后自动构建，完成后在 Actions 的 Artifacts 中下载 `app-debug-apk`。

本地构建：
```bash
gradle assembleDebug
产物在 app/build/outputs/apk/debug/app-debug.apk。

依赖与致谢

- Shizuku（dev.rikka.shizuku:api/provider:13.1.5）：shell 身份只读输入设备
- Liquid-Glass-Android（JitPack）：底部 / 侧边液态玻璃导航（View 体系）

已知限制

- 普通模式仅能读取应用自身焦点窗口的输入事件
- 部分厂商系统限制 shell 读取 /dev/input 时，高级模式不可用
- 平板端的玻璃动态模糊可能带来一定性能开销

联系方式

- 官网：https://qianqiu.org
- 反馈邮箱：dpeng969@gmail.com
- Telegram 频道：@QQJHFX / @YIHUANMOD / @XQ123NB
- 项目地址：https://github.com/dpeng969-lang/xbox-overlay
