package com.hireperch.capture;

import com.hireperch.application.Source;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

public final class JobUrls {

  private JobUrls() {}

  /**
   * Drops the fragment, tracking parameters and a trailing slash, and lowercases scheme and host,
   * so the same posting maps to one URL.
   */
  public static String normalize(String url) {
    try {
      URI u = new URI(url.strip());
      if (u.getScheme() == null || u.getRawAuthority() == null) return url.strip();
      String path = u.getRawPath() == null || u.getRawPath().isEmpty() ? "/" : u.getRawPath();
      if (path.length() > 1 && path.endsWith("/")) path = path.substring(0, path.length() - 1);
      StringBuilder out =
          new StringBuilder()
              .append(u.getScheme().toLowerCase(Locale.ROOT))
              .append("://")
              .append(u.getRawAuthority().toLowerCase(Locale.ROOT))
              .append(path);
      if (u.getRawQuery() != null) {
        String query =
            Arrays.stream(u.getRawQuery().split("&"))
                .filter(p -> !p.isBlank())
                .filter(p -> !isTracking(p.split("=", 2)[0].toLowerCase(Locale.ROOT)))
                .collect(Collectors.joining("&"));
        if (!query.isEmpty()) out.append('?').append(query);
      }
      return out.toString();
    } catch (URISyntaxException e) {
      return url.strip();
    }
  }

  private static boolean isTracking(String key) {
    return key.startsWith("utm_")
        || key.equals("trk")
        || key.equals("trkinfo")
        || key.equals("refid")
        || key.equals("trackingid")
        || key.equals("lipi")
        || key.equals("ref")
        || key.equals("source")
        || key.equals("from")
        || key.equals("fbclid")
        || key.equals("gclid");
  }

  static Source sourceFor(String url) {
    try {
      String host = new URI(url).getHost();
      if (host == null) return Source.OTHER;
      host = host.toLowerCase(Locale.ROOT);
      if (host.endsWith("linkedin.com")) return Source.LINKEDIN;
      if (host.endsWith("kariyer.net")) return Source.KARIYER_NET;
      if (host.endsWith("techcareer.net")) return Source.TECHCAREER;
      if (host.endsWith("youthall.com")) return Source.YOUTHALL;
      if (host.contains("indeed.")) return Source.INDEED;
      return Source.COMPANY_SITE;
    } catch (URISyntaxException e) {
      return Source.OTHER;
    }
  }
}
