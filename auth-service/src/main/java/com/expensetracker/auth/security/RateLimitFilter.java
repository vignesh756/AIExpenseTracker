package com.expensetracker.auth.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitFilter.class);

    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;
    private final long requestsPerMinute;

    public RateLimitFilter(ObjectMapper objectMapper,
                           @Value("${rate-limit.requests-per-minute:10}") long requestsPerMinute) {
        this.objectMapper      = objectMapper;
        this.requestsPerMinute = requestsPerMinute;
        log.info("RateLimitFilter initialized: {} requests/minute on /login and /register", requestsPerMinute);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (!isRateLimitedPath(path)) {
            chain.doFilter(request, response);
            return;
        }

        String ip     = request.getRemoteAddr();
        Bucket bucket = buckets.computeIfAbsent(ip, k -> newBucket());

        if (bucket.tryConsume(1)) {
            log.debug("Rate limit check passed: ip={}, path={}, remaining={}",
                    ip, path, bucket.getAvailableTokens());
            chain.doFilter(request, response);
        } else {
            log.warn("Rate limit exceeded: ip={}, path={}", ip, path);
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            objectMapper.writeValue(response.getWriter(), Map.of(
                    "timestamp", Instant.now().toString(),
                    "status",    429,
                    "code",      "RATE_LIMIT_EXCEEDED",
                    "message",   "Too many requests. Try again in 60 seconds.",
                    "path",      path
            ));
        }
    }

    private boolean isRateLimitedPath(String path) {
        return path.endsWith("/login") || path.endsWith("/register");
    }

    private Bucket newBucket() {
        return Bucket.builder()
                .addLimit(Bandwidth.builder()
                        .capacity(requestsPerMinute)
                        .refillIntervally(requestsPerMinute, Duration.ofMinutes(1))
                        .build())
                .build();
    }
}
