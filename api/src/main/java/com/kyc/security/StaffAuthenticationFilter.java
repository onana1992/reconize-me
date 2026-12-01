package com.kyc.security;

import com.kyc.services.StaffSessionService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class StaffAuthenticationFilter extends OncePerRequestFilter {

    private final StaffSessionService sessions;
    private final AuthenticationEntryPoint authenticationEntryPoint;

    public StaffAuthenticationFilter(
            StaffSessionService sessions, RestAuthenticationEntryPoint authenticationEntryPoint) {
        this.sessions = sessions;
        this.authenticationEntryPoint = authenticationEntryPoint;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = normalized(request);
        if (!path.startsWith("/v1/admin/") && !"/v1/admin".equals(path)) {
            return true;
        }
        String method = request.getMethod();
        if ("POST".equalsIgnoreCase(method) && "/v1/admin/login".equals(path)) {
            return true;
        }
        if ("GET".equalsIgnoreCase(method) && "/v1/admin/invites".equals(path)) {
            return true;
        }
        return "POST".equalsIgnoreCase(method) && "/v1/admin/invites/accept".equals(path);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        var principal = sessions.authenticate(cookie(request));
        if (principal.isEmpty()) {
            authenticationEntryPoint.commence(request, response, new BadCredentialsException("missing session"));
            return;
        }
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                principal.get(), null, List.of(new SimpleGrantedAuthority("ROLE_STAFF")));
        SecurityContextHolder.getContext().setAuthentication(authentication);
        filterChain.doFilter(request, response);
    }

    private static String cookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (StaffSessionService.COOKIE_NAME.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    private static String normalized(HttpServletRequest request) {
        String path = request.getRequestURI();
        String context = request.getContextPath();
        if (context != null && !context.isEmpty() && path.startsWith(context)) {
            path = path.substring(context.length());
        }
        return path;
    }
}
