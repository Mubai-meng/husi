# Husi（虎兕）

Husi 是一个基于代理集合（proxy-set）的跨平台代理工具集，面向非专业用户设计，开箱即用。

## 📲 安装与运行

### Android

[![通过 Obtainium 获取](./docs/assets/badge_obtainium.png)](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.fr.husi%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fxchacha20-poly1305%2Fhusi%22%2C%22author%22%3A%22xchacha20-poly1305%22%2C%22name%22%3A%22husi%22%2C%22preferredApkIndex%22%3A0%2C%22additionalSettings%22%3A%22%7B%5C%22filterReleaseTitlesByRegEx%5C%22%3A%5C%22%5E%28%3F%21plugin-%29%5C%22%2C%5C%22includePrereleases%5C%22%3Afalse%7D%22%7D)

或 [预发布版](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.fr.husi%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fxchacha20-poly1305%2Fhusi%22%2C%22author%22%3A%22xchacha20-poly1305%22%2C%22name%22%3A%22husi%22%2C%22preferredApkIndex%22%3A0%2C%22additionalSettings%22%3A%22%7B%5C%22filterReleaseTitlesByRegEx%5C%22%3A%5C%22%5E%28%3F%21plugin-%29%5C%22%2C%5C%22includePrereleases%5C%22%3Atrue%7D%22%7D)

### 桌面端

* **Java 要求：** 标准发行包（`deb`、`rpm`、`pacman`、`tarball`、`.dmg`，以及标准 Windows `.zip` / `.msi`）不内置 JRE，需要系统安装 **Java 运行时 ≥ 21**。`AppImage`、`Flatpak` 和 Windows `-jbr` 发行包内置了经 `jlink` 裁剪的 [JetBrains Runtime](https://github.com/JetBrains/JetBrainsRuntime)，无需系统 Java。
* **权限模型：** 启动器与界面以非特权用户身份运行；特权操作位于独立的 `husi-core` 守护进程中（通过 `husi-core service install` 安装，支持 systemd / launchd / Windows SCM 服务 `husi-daemon`）。未安装守护进程时，界面会退化为非特权会话宿主；TUN 功能需要守护进程（Linux 上也可使用 NetworkManager）。

#### Linux

* **原生发行包（`deb`、`rpm`、`pacman`）：** 安装时自动配置并启用守护进程，同时附带 polkit 动作，让提权提示中能清晰显示守护进程名称。
* **免 root 安装：**
  * **`tarball`（`.tar.zst`）：** 解压出可移植的应用目录，自带安装脚本：

    ```shell
    ./install.sh                     # 安装到 ~/.local，全程无需 root
    ./install.sh --with-daemon       # 同时通过 pkexec 安装守护进程
    ./install.sh --prefix /opt/husi  # 或指定其他安装路径
    ```

    `install.sh` 会将目录复制到 `<prefix>/lib`，在 `<prefix>/bin` 创建符号链接，并在 `$XDG_DATA_HOME` 下注册桌面入口与图标（使用绝对路径，因此无论 `<prefix>/bin` 是否在 `PATH` 中，应用菜单与 URL Scheme 均可正常工作），同时生成对应的 `uninstall.sh`。不使用 `--with-daemon` 时全程不会请求提权；Husi 仍可作为本地代理运行，TUN 可使用 NetworkManager，或稍后从设置中安装守护进程。
  * **`AppImage`：** 单文件自包含发行包，内置 JetBrains Runtime。
  * **`Flatpak`：** 沙箱化发行包，同样内置运行时。

  在 tarball 与 AppImage 安装方式下，通过 `pkexec` 安装守护进程时会使用通用 polkit 提示，因为 `husi-core` 位于用户可写的前缀目录下；也可以直接以 root 运行 `husi-core service install`。
* **配置目录：** 优先使用 `$XDG_CONFIG_HOME/husi/`，未设置时使用 `$HOME/.config/husi/`。启动器会读取其中的可选用户配置文件：
  * `<config-dir>/husi/desktop-java-opts.conf` —— JVM 参数
  * `<config-dir>/husi/desktop-app-args.conf` —— 应用启动参数

#### macOS

从 `.dmg` 镜像安装 `Husi.app`（需要系统 Java 21+）。可选用户配置文件位于：

* `~/Library/Application Support/husi/desktop-java-opts.conf` —— JVM 参数
* `~/Library/Application Support/husi/desktop-app-args.conf` —— 应用启动参数

#### Windows

Windows 发行版分为两对：

* 标准 `.zip` 与 `.msi`（需要系统 Java 21+）。
* `-jbr.zip` 与 `-jbr.msi`（在启动器旁的 `runtime\` 目录内置 JetBrains Runtime；启动器优先使用它，除非通过 `JAVA` 环境变量覆盖）。

MSI 以当前用户身份免提权安装到 `%LOCALAPPDATA%\Programs\Husi`，创建开始菜单与桌面快捷方式，并注册已配置的 URL Scheme。如需自定义安装目录，执行 `msiexec /i <package>.msi INSTALLFOLDER="C:\path\to\Husi"`（静默安装加 `/qn`）。

> [!NOTE]
> **从 NSIS 迁移：** 安装 MSI 前请先卸载旧的 NSIS 版本。MSI 不会迁移旧卸载项，也不接管其文件。用户配置仍保留在应用数据目录中。

Windows 启动器以非特权身份运行；TUN 需要将 `husi-core` 守护进程安装为 Windows 服务（通过设置界面，或在管理员终端中执行 `husi-core service install`）。MSI 不会安装或移除该服务；没有服务时，界面会退化为非特权会话宿主。

| 内容 | 位置 | 安装方式 |
|---|---|---|
| 界面（启动器、jar 与内置核心） | `%LOCALAPPDATA%\Programs\Husi` | 由 MSI 安装，按用户安装，无需提权 |
| 守护进程（服务运行的核心） | `%ProgramFiles%\husi` | `husi-core service install`，需提权 |
| 守护进程状态（快照、所有权） | `%ProgramData%\husi` | 由守护进程自身管理 |

如不再需要该服务，请在卸载应用前于管理员终端中执行 `husi-core service uninstall`（加 `--purge` 可一并移除 `%ProgramData%\husi`）。MSI 升级后，请从设置中更新已有服务，以部署新的核心。

官方 Windows 发行包使用自签名证书进行了 Authenticode 签名；指纹与校验方法见 [release/windows/README.md](./release/windows/README.md)。

#### 命令行用法

```shell
$ com.fr.husi --help
用法：com.fr.husi [<选项>] [<深度链接>]...

选项：
  -d, --dir=<路径>       数据目录
  -l, --log-level=<int>  日志级别覆盖（0-6）
  -m, --many             忽略已存在的实例
  -b, --background       启动时不打开主窗口
  -h, --help             显示此消息并退出

参数：
  <深度链接>  深度链接
```

`<深度链接>` 支持导入订阅的 URL（见 [订阅导入链接](./docs/subscription-link.md)）。

### 🌐 Web 仪表盘

Web 仪表盘（Wasm）同时支持 sing-box API 与 Clash API（包括 [reF1nd/sing-box](https://github.com/reF1nd/sing-box) 与 [vernesong/mihomo](https://github.com/vernesong/mihomo) 的 Smart 扩展）。

应用诊断信息会输出到浏览器控制台：过滤 `[husi` 关键字，并开启 **Verbose** 级别，即可查看请求耗时与订阅状态变化。

由于开发迭代较快，推荐使用在线托管版本。受 [Firefox WebSocket 局域网访问缺陷](https://bugzilla.mozilla.org/show_bug.cgi?id=2081728) 影响，Firefox 用户请改用下载版本。

#### 核心配置

##### `sing-box`

[sing-box API 服务](https://sing-box.sagernet.org/configuration/service/api/)：

**在线模式**

```json
{
  "services": [
    {
      "type": "api",
      "access_control_allow_origin": [
        "http://127.0.0.1",
        "https://xchacha20-poly1305.github.io/husi"
      ],
      "access_control_allow_private_network": true,
      "dashboard": {
        "enabled": false
      }
    }
  ]
}
```

**下载模式**

```json
{
  "services": [
    {
      "type": "api",
      "dashboard": {
        "enabled": true,
        "download_url": "https://github.com/xchacha20-poly1305/husi/archive/refs/heads/gh-pages.zip"
      }
    }
  ]
}
```

[sing-box 实验性 Clash API](https://sing-box.sagernet.org/configuration/experimental/clash-api/)：

**在线模式**

```json
{
  "experimental": {
    "clash_api": {
      "access_control_allow_origin": [
        "http://127.0.0.1",
        "https://xchacha20-poly1305.github.io/husi"
      ],
      "access_control_allow_private_network": true
    }
  }
}
```

**外部模式**

```json
{
  "experimental": {
    "clash_api": {
      "external_ui": "ui",
      "external_ui_download_url": "https://github.com/xchacha20-poly1305/husi/archive/refs/heads/gh-pages.zip"
    }
  }
}
```

##### `mihomo`

**下载模式**

```yaml
external-ui: ui
external-ui-url: "https://github.com/xchacha20-poly1305/husi/archive/refs/heads/gh-pages.zip"
```

## 📚 文档

* [用户文档（Wiki）](https://github.com/xchacha20-poly1305/husi/wiki)
* [守护进程宿主（`husi-core run` 与 `daemon.json`）](./docs/daemon.md)
* [配置界面快捷键](./docs/hotkeys.md)
* [自定义插件](./docs/custom-plugin.md)
* [Android 原生插件规范](./docs/android-plugin.md)
* [订阅导入链接（`husi://subscription`）](./docs/subscription-link.md)

## 🛠️ 参与与构建

* [贡献指南](./CONTRIBUTING.md) —— 参与方式、开发环境搭建、常用命令与架构说明
* [构建与打包指南](./docs/build.md) —— 可复现编译、交叉编译、原生打包与签名
* [代码风格指南](./docs/code-style.md) —— Go、Kotlin 与跨平台路径规范

### 📚 本地化

Husi 缺少你的语言，或翻译有误、不完整？欢迎在 [Weblate](https://hosted.weblate.org/engage/husi/) 上协助翻译。

[![翻译进度](https://hosted.weblate.org/widgets/husi/-/horizontal-auto.svg)](https://hosted.weblate.org/engage/husi/)

## 📖 许可证

[GPL-3.0 或更高版本](./LICENSE)

## 🌐 GeoIP 数据

Husi 可生成并使用源自 MaxMind GeoLite2 数据的 GeoIP 规则集资源。GeoLite2 数据由 MaxMind 创建，受
[GeoLite2 最终用户许可协议](https://www.maxmind.com/en/geolite/eula) 及相关署名与更新要求约束。

第三方镜像或重新发布的 GeoLite2 数据库文件不会赋予超出 MaxMind 条款的额外权利。如果你构建、再分发
或使用带 GeoIP 资源的 Husi，请自行确保对这些资源使用与再分发的方式符合适用的 MaxMind 许可条款。

## 🤝 致谢

* [SagerNet/sing-box](https://github.com/SagerNet/sing-box)
* [shadowsocks/shadowsocks-android](https://github.com/shadowsocks/shadowsocks-android)
* [SagerNet/SagerNet](https://github.com/SagerNet/SagerNet)
* [XTLS/AnXray](https://github.com/XTLS/AnXray)
* [MatsuriDayo/NekoBoxForAndroid](https://github.com/MatsuriDayo/NekoBoxForAndroid)
* [SagerNet/sing-box-for-android](https://github.com/SagerNet/sing-box-for-android)
* [AntiNeko/CatBoxForAndroid](https://github.com/AntiNeko/CatBoxForAndroid)
* [MetaCubeX/ClashMetaForAndroid](https://github.com/MetaCubeX/ClashMetaForAndroid)
* [dyhkwong/Exclave](https://github.com/dyhkwong/Exclave)
* [chen08209/FlClash](https://github.com/chen08209/FlClash)
* [appshubcc/Bettbox](https://github.com/appshubcc/Bettbox)
* [Zephyruso/zashboard](https://github.com/Zephyruso/zashboard)
* [RikkaApps/RikkaX](https://github.com/RikkaApps/RikkaX)

开发支持

* [![](https://resources.jetbrains.com/storage/products/company/brand/logos/jetbrains.svg)](https://www.jetbrains.com)

  JetBrains 强大的 IDE。
