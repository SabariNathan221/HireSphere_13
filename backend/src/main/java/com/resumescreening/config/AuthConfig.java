package com.resumescreening.config;

import com.resumescreening.service.AuthService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/** Requires a bearer token on every /api request except sign-in and first-run setup. */
@Configuration
public class AuthConfig {
    public static final String USER = "authUser";

    @Bean
    FilterRegistrationBean<OncePerRequestFilter> authFilter(AuthService auth,
            @Value("${app.cors.allowed-origins:http://localhost:5173}") List<String> origins) {
        OncePerRequestFilter filter = new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
                    throws ServletException, IOException {
                String path = req.getRequestURI().substring(req.getContextPath().length());
                String header = req.getHeader("Authorization");
                if (header != null && header.startsWith("Bearer ")) {
                    auth.authenticate(header.substring(7)).ifPresent(u -> req.setAttribute(USER, u));
                }
                boolean open = req.getMethod().equals("OPTIONS") || path.equals("/api/auth/status")
                        || path.equals("/api/auth/login") || (path.equals("/api/auth/register") && auth.needsSetup());
                if (!open && req.getAttribute(USER) == null) {
                    String origin = req.getHeader("Origin");
                    if (origin != null && origins.contains(origin)) {
                        res.setHeader("Access-Control-Allow-Origin", origin);
                    }
                    res.setStatus(401);
                    res.setContentType("application/json");
                    res.getWriter().write("{\"status\":401,\"message\":\"Please sign in.\"}");
                    return;
                }
                res.setHeader("Cache-Control", "no-store");
                res.setHeader("X-Content-Type-Options", "nosniff");
                chain.doFilter(req, res);
            }
        };
        FilterRegistrationBean<OncePerRequestFilter> bean = new FilterRegistrationBean<>(filter);
        bean.addUrlPatterns("/api/*");
        return bean;
    }
}
