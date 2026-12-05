package org.example.kumaviewer;

import java.net.URI;
import java.util.Locale;

/** Validates an origin, not a URL carrying credentials or a deep link. */
public final class ServerAddress {
    private ServerAddress() {}

    public static String normalize(String input, String httpHost, int httpPort) {
        if (input == null) return null;
        try {
            URI uri = new URI(input.trim());
            String scheme = uri.getScheme();
            String host = uri.getHost();
            if (host == null || uri.getRawUserInfo() != null || uri.getRawQuery() != null
                    || uri.getRawFragment() != null || uri.getPort() > 65535
                    || uri.getPort() == 0 || uri.getPort() < -1) return null;
            if (uri.getRawPath() != null && !uri.getRawPath().isEmpty()
                    && !"/".equals(uri.getRawPath())) return null;
            boolean https = "https".equalsIgnoreCase(scheme);
            boolean allowedHttp = "http".equalsIgnoreCase(scheme) && httpHost != null
                    && !httpHost.isEmpty() && host.equalsIgnoreCase(httpHost)
                    && (uri.getPort() == -1 ? 80 : uri.getPort()) == httpPort;
            if (!https && !allowedHttp) return null;
            host = host.toLowerCase(Locale.ROOT);
            if (host.contains(":") && !host.startsWith("[")) host = "[" + host + "]";
            return scheme.toLowerCase(Locale.ROOT) + "://" + host
                    + (uri.getPort() == -1 ? "" : ":" + uri.getPort());
        } catch (Exception ignored) {
            return null;
        }
    }
}
