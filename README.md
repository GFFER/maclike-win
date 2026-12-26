<div align="center">

<img src="packaging/icon-preview.png" width="96" alt="MacLike"/>

# MacLike

**给 Windows 10/11 加上像 Mac 一样的护眼与自动深浅色。**

夜览 · 节律亮度 · 自动深浅色 —— 点开即用，常驻托盘，纯本地。

</div>

---

## 1. 一句话简介

MacLike 是一个 Windows 托盘小工具，按日出日落自动把屏幕调暖、调暗，并切换系统深浅色外观。

## 2. 功能块

| 功能 | 说明 | 状态 |
|---|---|---|
| 夜览 | 按经纬度计算日出日落（或固定时间），日落后叠加暖色、日出淡出；强度 0–100、过渡 0–60 分钟可调 | 可用 |
| 节律亮度 | 白天保持设定亮度，入夜后自动调暗到夜间亮度（软件调光，不依赖显示器 DDC） | 可用 |
| 自动深浅色 | 夜间系数 ≥ 0.5 时把 Windows 应用与系统外观切为深色，白天切回浅色 | 可用 |
| 托盘与设置窗口 | 托盘右键单项开关、双击打开设置；Swing 设置窗口可调强度、亮度、时间、经纬度 | 可用 |
| 开机自启 | 写入当前用户 `Run` 键，可在托盘一键开关，不需要管理员 | 可用 |
| 原彩显示 | 需要环境光传感器或摄像头做实时色温校正，当前版本未实现 | 计划 |

## 3. 优劣势

**优势**

1. **解压即用**：自带运行时，单个 `MacLike.exe`（目录约 109 MB），不需要安装 Java，不需要管理员权限。
2. **纯本地**：不联网、无遥测、不装驱动；只写 `%APPDATA%\MacLike\*` 与当前用户注册表（`Themes\Personalize`、`Run`），卸载即清。
3. **配置透明**：所有参数都在 `%APPDATA%\MacLike\config.properties`（UTF-8 文本），可手工修改，改完在设置窗口点「应用」即生效。

**劣势**

1. **不是硬件级调光**：用置顶点击穿透的覆盖层做滤色与调暗，纯黑会轻微发灰、对比度略降；原因是部分显示驱动与远程桌面不提供 gamma/DDC 调光接口。
2. **「自动亮度」是节律近似**：没有环境光传感器，亮度夜间按日出日落曲线变化，不会随室内开灯实时变化；需要精确响应可选带光传感器的设备或手动调「夜间亮度」。
3. **覆盖层的边界**：独占全屏游戏、以管理员身份运行的窗口可能盖住滤镜；多显示器按整个虚拟桌面统一覆盖，不能每屏单独设强度。

## 4. 适用机型

| 项 | 说明 |
|---|---|
| 系统 | Windows 10 1903 及以上（19045 实测） / Windows 11，x64 |
| 架构 | x64（内置 x64 运行时） |
| 依赖 | 无运行时依赖；重新构建需要 JDK 22+（本项目用 JDK 25） |
| 权限 | 普通用户即可；不需要管理员，不安装服务与驱动 |
| 不支持 | Windows 7/8、ARM64、macOS、Linux；需要真实改变背光或显示器白点的场景 |

## 5. 安装

1. 打开 [Releases](../../releases)，下载最新的 `MacLike-<版本>-windows-x64.zip`。
2. 解压到任意目录，例如 `D:\Apps\MacLike\`（路径不要含中文和空格更省心）。
3. 双击 `MacLike.exe`：首次会打开设置窗口，托盘出现月牙图标，功能立刻生效。
4. 如果弹出 SmartScreen 提示，点「更多信息 → 仍要运行」（项目未购买代码签名证书）。
5. 想开机自启：右键托盘图标 → 勾选「开机自启动」。

> 权限说明：安装过程不写系统目录、不改系统服务，只读写当前用户的 `%APPDATA%\MacLike\` 和当前用户注册表。

## 6. 使用

- **右键托盘月牙图标**：打开设置… / 启用 MacLike / 夜览 / 节律亮度 / 自动深浅色 / 开机自启动 / 关于 / 退出。
- **双击托盘图标**：打开设置窗口。
- **设置窗口**：调「夜览强度」「白天亮度」「夜间亮度」「过渡时长」；计划可在「按经纬度自动」与「固定日落/日出」之间切换；点「应用」保存并立即生效，点「恢复默认」回到默认值。
- **配置文件**：`%APPDATA%\MacLike\config.properties`（UTF-8，键名见 `config.example.properties`）。
- **日志**：`%APPDATA%\MacLike\maclike.log.0`（超过 1 MB 轮转，最多 3 个）。

命令行参数：

```text
MacLike.exe                打开设置窗口并常驻托盘
MacLike.exe --minimized    只驻留托盘（开机自启用）
MacLike.exe --dry-run      只计算并写日志，不改屏幕（排障用，1.5 秒后退出）
MacLike.exe --version      显示版本
MacLike.exe --help         帮助
```

**典型场景**：把经纬度填成所在城市（默认北京），过渡设 30 分钟；傍晚日落后屏幕逐渐变暖，夜间自动压暗并切到深色外观；第二天日出后自动恢复，全程不用手动操作。

## 7. 更新与回滚

- **升级**：托盘右键退出旧版 → 解压新版 zip 覆盖原目录 → 重新启动；配置在 `%APPDATA%\MacLike\`，升级不丢配置。
- **回滚**：旧版本 zip 保留在 Releases，解压覆盖原目录即可退回；如旧版不认识新配置键，会自动忽略，不影响启动。
- **卸载**：托盘退出 → 若开了「开机自启动」先取消勾选 → 删除程序目录 → 可选删除 `%APPDATA%\MacLike\`。
  - 注意：如果卸载时系统正处在「自动深浅色」切到的深色模式，卸载不会自动切回，请到 Windows「设置 → 个性化 → 颜色」手动改回浅色。

## 8. 已知问题 · 版本历史 · 许可证

**已知问题**

| 现象 | 原因 / 处理 |
|---|---|
| 全屏独占游戏看不到暖色/调暗效果 | 游戏窗口盖在最上层；可退出游戏后再看，或用无边框窗口模式 |
| 管理员窗口盖住滤镜 | 管理员窗口的 Z 序高于普通置顶窗口，属系统限制 |
| 远程桌面下色彩有偏差 | 覆盖层在 RDP/基本显示适配器会话里走软件合成，属预期 |
| 日志文件叫 `maclike.log.0` | Java 日志轮转的命名习惯，`.0` 即当前日志 |

**版本历史**

| 版本 | 日期 | 说明 |
|---|---|---|
| 0.1.0 | 2026-12-27 | 首个版本：夜览、节律亮度、自动深浅色、托盘、设置窗口、开机自启 |

更多见 [CHANGELOG.md](CHANGELOG.md)。

**许可证**：[MIT](LICENSE) © 2026 GFFER

---

## 仓库结构

```text
maclike-win/
├─ src/maclike/          Java 源码（FFM 直调 Win32，无 JNI、无第三方依赖）
├─ packaging/            应用图标（ico / png）
├─ scripts/build.bat     一键构建（javac → jar → jpackage app-image）
├─ config.example.properties  配置示例
├─ CHANGELOG.md
└─ LICENSE（MIT）
```

## 从源码构建

需要 JDK 22 及以上（开发用 JDK 25），Windows 上双击 `scripts\build.bat`，产物在 `dist\MacLike\MacLike.exe`。

```bat
javac -encoding UTF-8 -d build\classes src\maclike\*.java
jar --create --file build\jar\maclike.jar --main-class maclike.MacLike -C build\classes .
jpackage --type app-image --name MacLike --input build\jar --main-jar maclike.jar ^
  --main-class maclike.MacLike --dest dist ^
  --java-options "--enable-native-access=ALL-UNNAMED" --java-options "-Xmx96m" ^
  --add-modules java.desktop,java.logging --icon packaging\MacLike.ico ^
  --app-version 0.1.0 --vendor "MacLike OSS"
```
