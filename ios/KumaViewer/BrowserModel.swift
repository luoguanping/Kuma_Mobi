import Combine
import Foundation
@preconcurrency import WebKit

@MainActor
final class BrowserModel: NSObject, ObservableObject, WKNavigationDelegate, WKUIDelegate {
    @Published private(set) var server: URL?
    @Published private(set) var loading = false
    @Published private(set) var clearingData = false
    @Published var errorMessage: String?
    @Published var externalURL: URL?

    let webView: WKWebView
    private let defaults: UserDefaults
    private static let serverKey = "kumaServerOrigin"

    init(defaults: UserDefaults = .standard) {
        self.defaults = defaults
        let configuration = WKWebViewConfiguration()
        configuration.websiteDataStore = .default()
        configuration.preferences.javaScriptCanOpenWindowsAutomatically = false
        webView = WKWebView(frame: .zero, configuration: configuration)
        server = defaults.string(forKey: Self.serverKey).flatMap(ServerAddress.normalize)
        super.init()
        webView.navigationDelegate = self
        webView.uiDelegate = self
        webView.allowsBackForwardNavigationGestures = true
        home()
    }

    func setServer(_ url: URL) {
        guard let valid = ServerAddress.normalize(url.absoluteString), !clearingData else { return }
        webView.stopLoading()
        server = valid
        externalURL = nil
        defaults.set(valid.absoluteString, forKey: Self.serverKey)
        home()
    }

    func home() {
        guard let server, !clearingData else { return }
        errorMessage = nil
        loading = true
        webView.load(URLRequest(url: server, timeoutInterval: 30))
    }

    func reload() {
        guard server != nil, !clearingData else { return }
        errorMessage = nil
        if let current = webView.url, let server, ServerAddress.sameOrigin(current, server) {
            loading = true
            webView.reload()
        } else {
            home()
        }
    }

    func clearLogin() {
        guard !clearingData else { return }
        clearingData = true
        loading = false
        errorMessage = nil
        webView.stopLoading()
        // Wait for the blank page to finish before deleting data so the old page cannot recreate it.
        webView.loadHTMLString("", baseURL: nil)
    }

    private func removeWebsiteData() {
        webView.configuration.websiteDataStore.removeData(
            ofTypes: WKWebsiteDataStore.allWebsiteDataTypes(), modifiedSince: .distantPast
        ) { [weak self] in
            Task { @MainActor in
                guard let self else { return }
                self.clearingData = false
                self.home()
            }
        }
    }

    func webView(_ webView: WKWebView, decidePolicyFor action: WKNavigationAction,
                 decisionHandler: @escaping (WKNavigationActionPolicy) -> Void) {
        guard let url = action.request.url else { decisionHandler(.cancel); return }
        if url.absoluteString == "about:blank" {
            decisionHandler(.allow)
            return
        }
        guard !clearingData, let server else { decisionHandler(.cancel); return }
        guard url.scheme?.lowercased() == "https", url.user == nil, url.password == nil else {
            decisionHandler(.cancel)
            if action.targetFrame?.isMainFrame != false {
                loading = false
                errorMessage = "已阻止不安全的跳转；请使用 HTTPS 服务器。"
            }
            return
        }
        let mainNavigation = action.targetFrame == nil || action.targetFrame?.isMainFrame == true
        if mainNavigation && !ServerAddress.sameOrigin(url, server) {
            decisionHandler(.cancel)
            loading = false
            if action.navigationType == .linkActivated {
                externalURL = url
            } else {
                errorMessage = "页面跳转到了其他站点，已停止加载。请核对服务器地址。"
            }
            return
        }
        decisionHandler(.allow)
    }

    func webView(_ webView: WKWebView, createWebViewWith configuration: WKWebViewConfiguration,
                 for action: WKNavigationAction, windowFeatures: WKWindowFeatures) -> WKWebView? {
        if action.targetFrame == nil, let url = action.request.url,
           let server, ServerAddress.sameOrigin(url, server), !clearingData {
            webView.load(action.request)
        }
        return nil
    }

    func webView(_ webView: WKWebView, didStartProvisionalNavigation navigation: WKNavigation!) {
        if !clearingData { loading = true }
    }

    func webView(_ webView: WKWebView, didFinish navigation: WKNavigation!) {
        loading = false
        if clearingData && webView.url?.absoluteString == "about:blank" { removeWebsiteData() }
    }

    func webView(_ webView: WKWebView, didFail navigation: WKNavigation!, withError error: Error) {
        show(error)
    }

    func webView(_ webView: WKWebView, didFailProvisionalNavigation navigation: WKNavigation!, withError error: Error) {
        show(error)
    }

    func webViewWebContentProcessDidTerminate(_ webView: WKWebView) {
        loading = false
        errorMessage = "网页进程已停止，请点刷新重试。"
    }

    private func show(_ error: Error) {
        guard !clearingData, (error as NSError).code != NSURLErrorCancelled else { return }
        loading = false
        errorMessage = "无法加载 Kuma。请检查网络、VPN、服务器地址及 HTTPS 证书。\n这不代表被监控设备全部离线。"
    }
    // WebKit's default TLS handling remains in effect; invalid certificates are never bypassed.
}
