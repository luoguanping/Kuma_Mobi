# Kuma Viewer / Kuma 查看器

Android 与 iOS 的轻量 Uptime Kuma 查看器，使用现有 Kuma 页面和登录。非 Uptime Kuma 官方客户端。

## 平台入口

| 平台 | 源码 | 安装与状态 |
| --- | --- | --- |
| Android 8.0+ | 仓库根目录 | [下载已签名 APK](https://github.com/luoguanping/Kuma_Mobi/releases/tag/v1.0.0)；构建和地址策略测试通过 |
| iOS 16+ / iPadOS 16+ | [ios/](ios/) | [Xcode 自用安装说明](ios/README.md)；源码工程，无 IPA、TestFlight 或 App Store 分发版本 |

iOS 可使用免费 Apple 账号签名到自己的设备，需定期重新安装；具体步骤及验证范围见 iOS 文档。两端默认均需用户自行填写 HTTPS Kuma 地址，不包含部署凭据。

以下为 Android 版说明。

## 功能

- 首次使用手动填写服务器地址；没有预置账号、服务器或网络 ID。
- 保留 Kuma 的移动端页面、登录和“记住我”。
- 首页、刷新、服务器设置、清除本机登录数据。
- 网络失败和证书错误提示；不会把客户端连接失败解释为所有设备离线。
- 不内置 VPN 或后台轮询。通知由 Kuma 服务端另行配置。

**不是严格只读客户端**：完整 Kuma 页面保留当前账号已有的管理权限。

## 使用

需要 Android 8.0 或更新版本，以及可用的 Android System WebView。

1. 安装自行构建并签名的 APK。
2. 打开应用，点“服务器设置”，填写自己的 HTTPS 主地址，例如 `https://kuma.example.com`。示例域名不是演示服务，不会自动访问。
3. 确保手机可达服务器。如部署在私有网络，先自行连接 VPN、配置访问权限。
4. 使用自己的 Kuma 账号登录。保持登录由 Kuma 的会话机制决定，不保证永久有效。

当前支持部署在域名根路径的 Kuma；地址不接受子路径、查询参数、URL 中的账号密码或片段。

## 构建与测试

使用 Python 3、JDK 17+、Android SDK Platform 36、Build Tools 36.1.0；不需要 Gradle 或第三方 Java 库。配置自己机器上的 `JAVA_HOME` 和 `ANDROID_SDK_ROOT` 环境变量。

```sh
sdkmanager "platforms;android-36" "build-tools;36.1.0"
python3 build.py --test
python3 build.py
```

默认产物是 `dist/Kuma-Viewer-unsigned.apk`，不能直接安装。使用自己的发布密钥签名后再分发。工具路径以本机 SDK 为准：

```sh
apksigner sign --ks /path/to/release.jks --out Kuma-Viewer.apk dist/Kuma-Viewer-unsigned.apk
apksigner verify --verbose Kuma-Viewer.apk
```

`apksigner` 会询问签名口令；不要将发布密钥或口令提交到 Git。

本地快速测试可运行：

```sh
python3 build.py --debug
adb install dist/Kuma-Viewer-debug.apk
```

`--debug` 使用本机生成的开发签名，不是发布签名；开发密钥保存在被忽略的 `.signing/`。这里的 debug 指开发签名，不会启用 WebView 调试接口。默认构建不会生成任何密钥。输出目录不属于源码发布内容。

CI 工作流执行地址策略测试与未签名构建，不上传 APK、不使用部署凭据、不自动发布 Release。Android CI 已通过；后续提交结果以 GitHub Actions 为准。

## HTTP 私网部署

公开版默认仅支持 HTTPS，且不会绕过证书错误。如确需在受信任的私网使用 HTTP，按 [本地配置说明](docs/LOCAL_CONFIGURATION.md) 限定单个主机和端口后自行构建。不要把真实部署配置合并回公开仓库。

## 仓库结构

```text
AndroidManifest.xml
src/org/example/kumaviewer/  # 界面及地址策略
res/                        # 通用资源
tests/                      # 独立 JVM 地址策略测试
docs/                       # 本地部署与发布说明
build.py                    # SDK 命令行构建
.github/workflows/check.yml  # Android 构建检查
ios/                        # iOS 自用测试工程
.github/workflows/ios-check.yml # iOS 测试与模拟器构建
```

包名 `org.example.kumaviewer` 是通用示例命名空间。正式分发前改为自己控制的命名空间，并同步清单、Java 包、源码路径、测试与构建脚本。它不会覆盖具有不同包名的私人版本，也不会继承私人版本登录数据。

## 隐私与范围

唯一权限是 INTERNET。Cookie 与网页存储位于应用私有目录，禁用系统备份；设置中可清除登录数据。没有分析 SDK、原生 JavaScript 桥、本地文件读取或第三方 Cookie。跨站网页需确认后交给外部浏览器。WebView 本身可能加载服务器页面引用的资源。

“页面已加载”仅表示页面加载完成；实时连接和设备状态以 Kuma 页面为准。本应用不能独立验证 VPN 状态，也不会改变系统 VPN。

公共版已执行源码去敏检查、URL 策略测试和本地 APK 编译；此前专用版本的实体机验证不等于本公共版已完成全流程实体机验证。发布前请自行验证首次设置、登录、刷新、重开和断网恢复。

本发布包未添加开源许可证；发布者可自行选择后补充 `LICENSE`。应用名称不表示与 Uptime Kuma 官方存在关联。本仓库不包含 Uptime Kuma 服务端或前端源码。
