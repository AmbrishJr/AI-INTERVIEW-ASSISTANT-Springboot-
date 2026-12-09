package com.aicoach.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.io.ResourceLoader;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class WebConfig {

    @Bean
    public FilterRegistrationBean<RequestSizeLimitFilter> requestSizeLimitFilter(
            @Value("${app.request.max-body-bytes:131072}") long maxBodyBytes) {
        FilterRegistrationBean<RequestSizeLimitFilter> bean = new FilterRegistrationBean<>();
        bean.setFilter(new RequestSizeLimitFilter(maxBodyBytes));
        bean.addUrlPatterns("/api/*");
        bean.setOrder(Ordered.HIGHEST_PRECEDENCE + 1);
        return bean;
    }

    @Bean
    public FilterRegistrationBean<SpaFallbackFilter> spaFallbackFilter(ResourceLoader resourceLoader) {
        FilterRegistrationBean<SpaFallbackFilter> bean = new FilterRegistrationBean<>();
        bean.setFilter(new SpaFallbackFilter(resourceLoader));
        bean.addUrlPatterns("/*");
        // Run after Spring Security (-100) and the request-size filter.
        bean.setOrder(0);
        return bean;
    }

    public static class RequestSizeLimitFilter extends OncePerRequestFilter {

        private final long maxBodyBytes;

        public RequestSizeLimitFilter(long maxBodyBytes) {
            this.maxBodyBytes = maxBodyBytes;
        }

        @Override
        protected void doFilterInternal(
                HttpServletRequest request,
                HttpServletResponse response,
                FilterChain filterChain) throws ServletException, IOException {
            if (request.getContentLengthLong() > maxBodyBytes) {
                writePayloadTooLarge(response);
                return;
            }

            // Buffer the (bounded) body so chunked requests without a Content-Length header are
            // also rejected with 413 instead of surfacing as a generic JSON parse error (400).
            byte[] body = readBody(request, maxBodyBytes);
            if (body == null) {
                writePayloadTooLarge(response);
                return;
            }

            filterChain.doFilter(new CachedBodyRequestWrapper(request, body), response);
        }

        private byte[] readBody(HttpServletRequest request, long maxBytes) throws IOException {
            if (request.getContentLengthLong() == 0) {
                return new byte[0];
            }
            ServletInputStream input = request.getInputStream();
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            long total = 0;
            int read;
            while ((read = input.read(buffer)) != -1) {
                total += read;
                if (total > maxBytes) {
                    return null;
                }
                output.write(buffer, 0, read);
            }
            return output.toByteArray();
        }

        private void writePayloadTooLarge(HttpServletResponse response) throws IOException {
            response.setStatus(413);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write("{\"message\":\"Request is too large\"}");
        }
    }

    private static final class CachedBodyRequestWrapper extends HttpServletRequestWrapper {

        private final byte[] body;

        CachedBodyRequestWrapper(HttpServletRequest request, byte[] body) {
            super(request);
            this.body = body;
        }

        @Override
        public int getContentLength() {
            return body.length;
        }

        @Override
        public long getContentLengthLong() {
            return body.length;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream input = new ByteArrayInputStream(body);
            return new ServletInputStream() {
                @Override
                public int read() {
                    return input.read();
                }

                @Override
                public int read(byte[] b, int off, int len) {
                    return input.read(b, off, len);
                }

                @Override
                public boolean isFinished() {
                    return input.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener readListener) {
                    throw new UnsupportedOperationException("Async request bodies are not supported");
                }
            };
        }

        @Override
        public BufferedReader getReader() throws IOException {
            String encoding = getCharacterEncoding() != null ? getCharacterEncoding() : StandardCharsets.UTF_8.name();
            return new BufferedReader(new InputStreamReader(getInputStream(), encoding));
        }
    }
}
