# 发布检查

本源码包已完成：

- 已用通用命名空间替换个人包名；未附带私人项目的 Git 历史。
- 未预置生产地址、VPN 网络 ID、节点 ID、账号或密码。
- 未附带截图、设备界面转储、真实监控记录、数据库、编译产物或签名密钥。
- 首次启动无默认服务器；HTTPS 是默认网络策略。
- 21 项服务器地址策略测试通过，本地未签名 APK 构建通过。
- GitHub 工作流仅进行测试及构建，不自动上传或发布。

发布者仍需处理：

1. 确定仓库名；需要正式分发 APK 时，将示例 Android 包名替换为自有命名空间。
2. 自行选择是否添加开源许可证；当前包不包含 `LICENSE`。
3. 在自己的 GitHub 仓库运行 CI，并在实际目标手机验证公共版首次设置与连接流程。
4. 如发布 APK，用独立发布密钥签名，私下备份密钥，不把密钥加入仓库。

## 上传方法

解压发布包，把项目目录内的文件放入一个新的仓库根目录；必须包含 `.github/` 和 `.gitignore` 等隐藏文件。不要把私人项目目录、原来的 APK 或 Git 历史一起复制进来。

```sh
git init
git add AndroidManifest.xml README.md build.py src res tests docs .github .gitignore
git diff --cached --stat
git diff --cached
```

确认暂存内容后，自行提交并添加目标 GitHub 仓库地址。此包不会执行远程推送。
