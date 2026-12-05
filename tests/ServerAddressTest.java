package org.example.kumaviewer;

public final class ServerAddressTest {
    public static void main(String[] args) {
        String[] good = {"https://kuma.example.com", "https://kuma.example.com:8443/", "https://[::1]:443", " HTTPS://KUMA.EXAMPLE.COM/ "};
        String[] bad = {"", "http://kuma.example.com", "javascript:alert(1)", "file:///etc/passwd", "https://user:pass@kuma.example.com", "https://kuma.example.com/dashboard", "https://kuma.example.com?token=test", "https://kuma.example.com#fragment", "https://kuma.example.com:0", "https://kuma.example.com:70000", "https://kuma.example.com/%2f", "https://kuma.example.com\\@other.example.com"};
        for (String url : good) require(ServerAddress.normalize(url, "", 3001) != null, "Rejected valid origin");
        for (String url : bad) require(ServerAddress.normalize(url, "", 3001) == null, "Accepted invalid origin");
        require(ServerAddress.normalize(null, "", 3001) == null, "Accepted null");
        require("https://kuma.example.com".equals(ServerAddress.normalize(" HTTPS://KUMA.EXAMPLE.COM/ ", "", 3001)), "Normalization failed");
        require(ServerAddress.normalize("http://kuma.example.com:3001", "kuma.example.com", 3001) != null, "Explicit HTTP origin rejected");
        require(ServerAddress.normalize("http://kuma.example.com:22", "kuma.example.com", 3001) == null, "HTTP port restriction failed");
        require(ServerAddress.normalize("http://other.example.com:3001", "kuma.example.com", 3001) == null, "HTTP host restriction failed");
        System.out.println("PASS: 21 server-address policy checks");
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
