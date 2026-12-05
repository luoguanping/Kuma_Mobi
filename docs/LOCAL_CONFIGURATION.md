# 本地配置

服务器地址由用户在 App 中输入，源代码不应保存实际部署地址。

默认只接受 HTTPS。要为自己的受信任私网构建 HTTP 版本，需要同时修改两处：

1. `res/values/config.xml` 的 `http_allowed_host` 填写目标主机，不包含协议或端口；`http_allowed_port` 填写端口。
2. `res/xml/network_security_config.xml` 增加该主机的精确 domain 规则，保持 base-config 禁止明文，不启用子域名匹配：

```xml
<network-security-config>
    <base-config cleartextTrafficPermitted="false" />
    <domain-config cleartextTrafficPermitted="true">
        <domain includeSubdomains="false">kuma.example.com</domain>
    </domain-config>
</network-security-config>
```

示例域名用于说明格式，应在私有副本中替换。Android 的 domain 规则不区分端口，App 地址策略额外限制用户选择的 HTTP 端口；页面内部的子资源仍由 Android 网络策略处理。

请使用独立私有副本保存实际配置，不提交生产域名、IP、网络 ID、账号或截图。不要通过允许全部 HTTP 或忽略证书错误解决连接问题。

## 发布前

- 检查 `git diff --cached`，仅提交通用源代码。
- `.gitignore` 不会删除已被追踪的文件；不要从私人项目复制整个 `.git` 历史。
- 不提交 `.signing/`、APK、设备转储、测试截图、日志、数据库或个人环境文件。
- 修改包名、确认分发许可和发布签名后再提供公开 APK。
