# Xbox Overlay

Android Xbox 手柄输入可视化原型，面向 Android 8.0+。

## 构建 APK
本仓库包含 GitHub Actions 工作流：推送源码后，在 GitHub 的 Actions 页面运行 Android Debug APK Build，完成后下载 `app-debug-apk` artifact。

## 当前限制
- 当前版本只在 Xbox Overlay 自身处于前台时读取手柄事件。
- 悬浮窗只是显示面板；Android 普通应用不能保证在其他游戏获得焦点时全局读取手柄输入。
- 不提供按键映射、自动点击或游戏辅助功能。
- 这是未经过实体设备验证的测试原型。
