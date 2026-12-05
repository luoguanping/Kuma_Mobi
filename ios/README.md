# Kuma Viewer for iOS — 自用测试工程

SwiftUI + WKWebView 查看器，沿用 Kuma 网页和现有登录，支持 iPhone / iPad（iOS 16+）。非 Uptime Kuma 官方客户端。

源码位于 Kuma_Mobi 仓库的 `ios/` 目录，供自行构建和个人设备测试；没有提供 IPA、TestFlight 或 App Store 分发版本。没有预置服务器、账户、密码、VPN 网络 ID 或签名材料。

## 功能

- 首次手动填写 HTTPS 主地址，支持自定义端口；没有默认连接。
- 首页、刷新、服务器设置、清除本机 Cookie / 网页存储。
- WKWebView 持久化登录数据；会话有效期由 Kuma 决定。
- 跨站链接需确认后交给外部浏览器；不绕过证书错误。
- 连接失败提示不会声称监控设备全部离线。
- 没有第三方库、JS 原生桥、统计 SDK、VPN 或后台轮询。

这不是强制只读界面：Kuma 网页会保留当前账户的管理权限。第三方站点跳转登录、文件导入导出和 JavaScript 弹窗尚未做兼容验证。

## 在自己的 iPhone 安装（免费 Apple 账号）

1. 安装与本机 macOS 兼容的完整 Xcode，并安装 iOS SDK / 所需模拟器组件。仅 Command Line Tools 不够。
2. 打开 `KumaViewer.xcodeproj`。
3. 在 Xcode Settings → Accounts 登录自己的 Apple 账号。
4. 选择 KumaViewer target → Signing & Capabilities，保留 Automatically manage signing，Team 选择自己的 Personal Team。
5. 将示例 Bundle Identifier `org.example.kumaviewer.ios` 改为自己的唯一标识。不需要把 Apple 密码或证书写进工程。
6. USB 连接 iPhone，信任电脑，按系统提示启用开发者模式；在 Xcode 选择该设备并点 Run。
7. 打开 App → 服务器设置 → 填写自己的 HTTPS Kuma 地址，再登录。

免费 Personal Team 的设备安装描述文件有效期为 7 天，到期需用 Xcode 重新构建并安装。不需要购买开发者会员，但不能借此通过 TestFlight 分发。请参考 [Apple 官方说明](https://developer.apple.com/help/account/basics/about-your-developer-account/)。

## 网络约束

当前版仅支持有效证书的 HTTPS 主地址，例如 `https://kuma.example.com:8443`；不接受 URL 内账户密码、子路径、查询参数、片段或 HTTP。

如果现有 Kuma 只有私网 HTTP 地址，本版暂时不能直接连接。需先为服务配置可验证证书的 HTTPS 入口，或以后另做有明确主机限制的本机专用配置。此工程没有修改任何服务器、防火墙、ZeroTier 或 Tailscale 设置。

私网部署先在 iPhone 连接自己的 VPN。系统如出现“本地网络”权限提示，仅用于访问你填写的服务器；应用不会扫描设备。通知仍建议由 Kuma 服务端发往 Telegram，不依赖 App 后台运行。

## 本地验证

```sh
sh test.sh
sh build-ios.sh
```

`test.sh` 使用 Command Line Tools 运行实际 URL 策略测试，并检查 Swift 语法和工程 plist。`build-ios.sh` 需要完整 Xcode，构建未签名的模拟器版本；该产物不能安装到 iPhone。

开发本机缺少完整 Xcode / iOS SDK。仓库的 iOS 工作流在 macOS runner 上执行策略测试和未签名模拟器构建，不上传安装包、不使用 Apple 账号。构建结果见 [iOS checks](https://github.com/luoguanping/Kuma_Mobi/actions/workflows/ios-check.yml)，已完成的验证见 [验证记录](VERIFICATION.md)。编译成功不等于完成运行验证；仍需验证首次设置、登录、刷新、后台再打开、会话过期、断网恢复、证书错误和清除登录数据。

## 文件

- `KumaViewer/`：界面、网页容器、地址策略与应用清单。
- `KumaViewer.xcodeproj/`：Xcode 工程与共享 scheme。
- `Tests/main.swift`：独立运行的地址 / 同源策略测试。
- `test.sh`、`build-ios.sh`：测试及模拟器构建入口。

网页可能加载其服务器引用的资源。服务器地址和网页会话存于应用容器，遵循系统备份规则；不要将设备容器、账户配置或签名文件添加到源码包中。
