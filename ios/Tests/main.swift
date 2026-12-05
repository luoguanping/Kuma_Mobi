import Foundation

var count = 0
func check(_ condition: @autoclosure () -> Bool, _ name: String) {
    count += 1
    if !condition() { fatalError("FAIL: \(name)") }
}
let valid = ["https://kuma.example.com", "https://kuma.example.com:8443/", "https://[::1]:443", " HTTPS://KUMA.EXAMPLE.COM/ "]
let invalid = ["", "http://kuma.example.com", "javascript:alert(1)", "file:///tmp/test", "https://user:pass@kuma.example.com", "https://kuma.example.com/dashboard", "https://kuma.example.com?token=test", "https://kuma.example.com#fragment", "https://kuma.example.com:0", "https://kuma.example.com:70000", "https://kuma.example.com/%2f", "https://kuma.example.com\\@other.example.com", "https://ku ma.example.com", "https://kuma.example.com\n.other.example.com", "https://", "https://kuma.example.com:-1"]
for value in valid { check(ServerAddress.normalize(value) != nil, "valid origin: \(value)") }
for value in invalid { check(ServerAddress.normalize(value) == nil, "invalid origin: \(value)") }
check(ServerAddress.normalize(" HTTPS://KUMA.EXAMPLE.COM/ ")?.absoluteString == "https://kuma.example.com", "normalization")
let origin = URL(string: "https://kuma.example.com")!
check(ServerAddress.sameOrigin(URL(string: "https://kuma.example.com/dashboard")!, origin), "dashboard navigation")
check(ServerAddress.sameOrigin(URL(string: "https://kuma.example.com:443/login")!, origin), "default HTTPS port")
check(!ServerAddress.sameOrigin(URL(string: "https://kuma.example.com:8443")!, origin), "different port")
check(!ServerAddress.sameOrigin(URL(string: "https://other.example.com")!, origin), "different host")
check(!ServerAddress.sameOrigin(URL(string: "http://kuma.example.com")!, origin), "HTTPS downgrade")
check(!ServerAddress.sameOrigin(URL(string: "https://user:pass@kuma.example.com")!, origin), "embedded credentials")
print("PASS: \(count) server address and origin checks")
