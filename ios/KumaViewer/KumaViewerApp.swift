import SwiftUI
@preconcurrency import WebKit

@main
@MainActor
struct KumaViewerApp: App {
    var body: some Scene {
        WindowGroup { ContentView() }
    }
}

@MainActor
struct ContentView: View {
    @StateObject private var browser = BrowserModel()
    @State private var showSettings = false
    @State private var confirmClear = false
    @Environment(\.openURL) private var openURL

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                if browser.loading || browser.clearingData {
                    ProgressView().padding(8).accessibilityLabel("正在加载")
                }
                if browser.server == nil {
                    VStack(spacing: 20) {
                        Image(systemName: "waveform.path.ecg").font(.system(size: 54)).foregroundStyle(.blue)
                        Text("连接你的 Kuma").font(.title2.bold())
                        Text("填写自己的 HTTPS 服务器地址，使用原有账号登录。私网服务器需要先连接 VPN。")
                            .multilineTextAlignment(.center).foregroundStyle(.secondary)
                        Button("服务器设置") { showSettings = true }.buttonStyle(.borderedProminent)
                    }.padding(32).frame(maxWidth: .infinity, maxHeight: .infinity)
                } else {
                    if let error = browser.errorMessage {
                        VStack(spacing: 10) {
                            Text(error).font(.callout)
                            Button("重新加载") { browser.home() }
                        }.padding().frame(maxWidth: .infinity).background(Color.orange.opacity(0.15))
                    }
                    KumaWebView(webView: browser.webView)
                }
            }
            .navigationTitle("Kuma 查看器")
            .toolbar {
                ToolbarItemGroup(placement: .primaryAction) {
                    Button { browser.home() } label: { Label("首页", systemImage: "house") }
                        .disabled(browser.server == nil || browser.clearingData)
                    Button { browser.reload() } label: { Label("刷新", systemImage: "arrow.clockwise") }
                        .disabled(browser.server == nil || browser.clearingData)
                    Menu {
                        Button("服务器设置") { showSettings = true }
                        Button("清除本机登录数据", role: .destructive) { confirmClear = true }
                            .disabled(browser.clearingData)
                    } label: { Label("设置", systemImage: "gearshape") }
                }
            }
            .sheet(isPresented: $showSettings) { ServerSettings(browser: browser) }
            .alert("清除登录数据？", isPresented: $confirmClear) {
                Button("取消", role: .cancel) { }
                Button("清除", role: .destructive) { browser.clearLogin() }
            } message: { Text("将清除本应用的 Cookie 与网页存储，之后需要重新登录。服务器上的监控配置不会被删除。") }
            .alert("在外部浏览器打开？", isPresented: Binding(
                get: { browser.externalURL != nil }, set: { if !$0 { browser.externalURL = nil } }
            )) {
                Button("取消", role: .cancel) { browser.externalURL = nil }
                Button("打开") {
                    if let url = browser.externalURL { openURL(url) }
                    browser.externalURL = nil
                }
            } message: { Text(browser.externalURL?.host ?? "外部站点") }
        }
    }
}

@MainActor
private struct ServerSettings: View {
    @ObservedObject var browser: BrowserModel
    @Environment(\.dismiss) private var dismiss
    @State private var address = ""
    @State private var validationMessage: String?

    var body: some View {
        NavigationStack {
            Form {
                Section("服务器地址") {
                    TextField("https://kuma.example.com", text: $address)
                        .textContentType(.URL)
                        .autocorrectionDisabled()
#if os(iOS)
                        .keyboardType(.URL)
                        .textInputAutocapitalization(.never)
#endif
                    if let validationMessage { Text(validationMessage).foregroundStyle(.red) }
                    Text("仅支持 HTTPS 主地址，可带端口；不要填写账号密码、路径或访问令牌。示例地址不会自动访问。")
                        .font(.footnote).foregroundStyle(.secondary)
                }
                Section("登录与网络") {
                    Text("登录状态由 Kuma 的会话机制决定。应用不会代填密码，不内置 VPN，也不在后台持续监控。")
                    Text("本应用保留当前 Kuma 账号的管理权限，并非强制只读。通知请在 Kuma 服务端配置。")
                }
            }
            .navigationTitle("服务器设置")
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("取消") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("保存") {
                        guard let url = ServerAddress.normalize(address) else {
                            validationMessage = "请输入有效的 HTTPS 主地址，例如 https://kuma.example.com:8443"
                            return
                        }
                        browser.setServer(url)
                        dismiss()
                    }.disabled(browser.clearingData)
                }
            }
            .onAppear { address = browser.server?.absoluteString ?? "" }
        }
    }
}

#if os(iOS)
private struct KumaWebView: UIViewRepresentable {
    let webView: WKWebView
    func makeUIView(context: Context) -> WKWebView { webView }
    func updateUIView(_ uiView: WKWebView, context: Context) { }
}
#else
// Enables local macOS type checking of the shared UI with Command Line Tools.
private struct KumaWebView: NSViewRepresentable {
    let webView: WKWebView
    func makeNSView(context: Context) -> WKWebView { webView }
    func updateNSView(_ nsView: WKWebView, context: Context) { }
}
#endif
