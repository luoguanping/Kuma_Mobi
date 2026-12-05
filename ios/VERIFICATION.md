# 本地验证记录

日期：2026-12-05。

已通过：

- 27 项 HTTPS 地址输入和同源导航策略测试，实际编译并运行。
- Swift 源文件语法检查。
- 应用 Info.plist、Xcode project.pbxproj、共享 scheme 与工程引用完整性检查。
- 使用本机 macOS SDK 对共享 SwiftUI / WebKit 代码执行类型检查，无错误；这是辅助检查，不覆盖 iOS 条件编译分支。
- 源码去敏检查：未发现已知私人服务器地址、密码、令牌、网络 ID、设备标识或本机用户路径。

GitHub CI 补充验证：

- [iOS checks #1](https://github.com/luoguanping/Kuma_Mobi/actions/runs/47504587381)：27 项策略测试、工程检查及未签名 iOS Simulator 构建均通过。
- 验证代码提交：`c3c37275c32a9328f4ed90ab8baf18c66b8b6d5b`。未使用 Apple 账号或签名凭据，没有上传模拟器产物。

未完成：

- 模拟器实际运行、iPhone 签名安装和实体机登录验证。
- 开发本机仍只有 Command Line Tools，没有完整 Xcode 与 iOS SDK；模拟器编译已通过 GitHub 的 macOS runner 完成，但不等于完成运行和真机验证。

源码公开于 Kuma_Mobi 仓库的 `ios/` 目录。后续提交的 CI 状态以 GitHub Actions 为准。本工程不含 IPA，不存在可直接安装到 iPhone 的构建产物，没有发布 iOS 分发版本。
