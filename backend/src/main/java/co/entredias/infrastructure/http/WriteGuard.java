package co.entredias.infrastructure.http;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
class WriteGuard extends OncePerRequestFilter {

  private final String mediaOrigin;

  WriteGuard(@org.springframework.beans.factory.annotation.Value("${R2_ENDPOINT:}") String endpoint) {
    mediaOrigin = endpoint.isBlank() ? "" : " " + java.net.URI.create(endpoint).toASCIIString();
  }

  protected void doFilterInternal(
      HttpServletRequest req, HttpServletResponse res, FilterChain chain)
      throws ServletException, IOException {
    if (req.getRequestURI().startsWith("/api/")) {
      res.setHeader("Cache-Control", "private, no-store");
      res.setHeader("X-Content-Type-Options", "nosniff");
      if (!Set.of("GET", "HEAD", "OPTIONS").contains(req.getMethod())
          && !"journal".equals(req.getHeader("X-Entre-Dias"))) {
        res.setStatus(403);
        res.setContentType("application/problem+json");
        res.getWriter().write("{\"title\":\"Forbidden\",\"status\":403,\"code\":\"FORBIDDEN\"}");
        return;
      }
    }
    res.setHeader(
        "Content-Security-Policy",
        "default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self'"
            + " data: blob:"
            + mediaOrigin
            + "; media-src 'self' blob:"
            + mediaOrigin
            + "; font-src 'self' data:; frame-ancestors 'none'; object-src 'none'; base-uri"
            + " 'self'");
    chain.doFilter(req, res);
  }
}
