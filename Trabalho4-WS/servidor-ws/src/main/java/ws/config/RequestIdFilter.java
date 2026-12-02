package ws.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.springframework.web.filter.OncePerRequestFilter;

public class RequestIdFilter extends OncePerRequestFilter {
  protected void doFilterInternal(
      HttpServletRequest req, HttpServletResponse res, FilterChain chain)
      throws ServletException, IOException {
    String id = req.getHeader("X-Request-Id");
    if (id == null || id.isBlank()) id = UUID.randomUUID().toString();
    res.setHeader("X-Request-Id", id);
    System.out.println("[HTTP " + id + "] " + req.getMethod() + " " + req.getRequestURI());
    chain.doFilter(req, res);
  }
}
