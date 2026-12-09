package com.aicoach.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Mirrors the Express production static handler: non-API GET routes that are not files fall back
 * to {@code index.html} so client-side routes such as /dashboard or unknown pages load the SPA.
 */
public class SpaFallbackFilter extends OncePerRequestFilter {

    private static final String INDEX_RESOURCE = "classpath:/static/index.html";

    private final ResourceLoader resourceLoader;

    public SpaFallbackFilter(ResourceLoader resourceLoader) {
        this.resourceLoader = resourceLoader;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        boolean getRequest = "GET".equals(request.getMethod()) || "HEAD".equals(request.getMethod());

        if (!getRequest
                || path.startsWith("/api")
                || path.startsWith("/actuator")
                || path.contains(".")) {
            filterChain.doFilter(request, response);
            return;
        }

        Resource index = resourceLoader.getResource(INDEX_RESOURCE);
        if (!index.exists()) {
            filterChain.doFilter(request, response);
            return;
        }

        response.setContentType(MediaType.TEXT_HTML_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        request.getRequestDispatcher("/index.html").forward(request, response);
    }
}
