# Changelog

## 0.1.0 — 2026-12-27

首个版本。

### 新增
- **夜览 Night Shift**：按经纬度计算日出日落（NOAA 近似），日落自动暖化、日出淡出，前后可配过渡时长；强度 0–100 可调。
- **节律亮度**：白天/夜间亮度分别可调；入夜自动压暗（覆盖层调光，不依赖显示器 DDC）。
- **自动深浅色外观**：日落切深色、日出切浅色（写 `Themes\Personalize` + `WM_SETTINGCHANGE("ImmersiveColorSet")`），幂等切换。
- **托盘常驻菜单**：总开关 / 夜览 / 节律亮度 / 自动深浅色 / 开机自启动 / 关于 / 退出；双击托盘打开设置。
- **设置窗口（Swing）**：开关、强度、亮度、过渡时长、计划模式（经纬度或固定时间）、恢复默认、应用即生效。
- **单实例**、**配置持久化**（`%APPDATA%\MacLike\config.properties`）、**日志**（`maclike.log.0`，1MB×3 轮转）。
- **命令行**：`--minimized`、`--dry-run`、`--version`、`--help`。
- **打包**：`scripts/build.bat`（javac → jar → jpackage app-image → `dist\MacLike\MacLike.exe`，自带运行时，双击即用）。
- 图标（月牙+星）为代码生成（`packaging/MacLike.ico`，程序内托盘图标亦为代码绘制）。

### 技术要点
- Java 25 Foreign Function & Memory API 直调 Win32：`CreateWindowExW` / `SetLayeredWindowAttributes` / `SendMessageTimeoutW` / `RegOpenKeyExW` 等，无 JNI、无 JNA、无第三方依赖。
- 覆盖层：`WS_EX_LAYERED | WS_EX_TRANSPARENT | WS_EX_TOPMOST | WS_EX_TOOLWINDOW | WS_EX_NOACTIVATE`，自绘 `WM_ERASEBKGND`，`WM_NCHITTEST → HTTRANSPARENT`，鼠标键盘完全穿透。
- 两层（暖色 + 黑色调暗）在 `Engine` 中合成为单层 alpha/颜色后下发，避免双窗口叠加复杂度。

### 已知限制
- 覆盖层是滤色/调暗，不是背光或 gamma 白点平移；纯黑会被轻微抬亮。
- 无环境光传感器/摄像头时「自动亮度」为昼夜节律近似。
- 独占全屏游戏可能覆盖在覆盖层之上。
- 仅 Windows 10 1809+ x64 验证（19045 实测）。
