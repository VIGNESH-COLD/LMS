package com.lms.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static Long resolveUserId(Authentication auth, HttpServletRequest request, JwtUtil jwtUtil) {
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser au && au.getId() != null) {
            return au.getId();
        }
        String header = request != null ? request.getHeader("Authorization") : null;
        if (header != null && header.startsWith("Bearer ")) {
            Long userId = jwtUtil.extractUserId(header.substring(7));
            if (userId != null) {
                return userId;
            }
        }
        throw new AccessDeniedException("Authenticated user ID could not be resolved");
    }

    public static boolean isAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
