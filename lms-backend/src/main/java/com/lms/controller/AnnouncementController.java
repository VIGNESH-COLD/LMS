package com.lms.controller;

import com.lms.config.JwtUtil;
import com.lms.config.SecurityUtils;
import com.lms.dto.AnnouncementRequest;
import com.lms.dto.AnnouncementResponse;
import com.lms.model.Announcement;
import com.lms.service.AnnouncementService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/announcements")
@RequiredArgsConstructor
public class AnnouncementController {

    private static final Set<String> ALLOWED_ROLES = Set.of("ALL", "STUDENT", "INSTRUCTOR");

    private final AnnouncementService announcementService;
    private final JwtUtil jwtUtil;

    @GetMapping
    public ResponseEntity<List<AnnouncementResponse>> getAll() {
        return ResponseEntity.ok(announcementService.getAll().stream().map(AnnouncementResponse::from).toList());
    }

    @GetMapping("/role/{role}")
    public ResponseEntity<List<AnnouncementResponse>> getForRole(@PathVariable String role) {
        String normalizedRole = role != null ? role.trim().toUpperCase() : "";
        if (!ALLOWED_ROLES.contains(normalizedRole)) {
            throw new IllegalArgumentException("Invalid role: " + role);
        }
        return ResponseEntity.ok(announcementService.getForRole(normalizedRole).stream()
                .map(AnnouncementResponse::from)
                .toList());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'INSTRUCTOR')")
    public ResponseEntity<AnnouncementResponse> create(
            @Valid @RequestBody AnnouncementRequest req,
            Authentication auth,
            HttpServletRequest request) {
        Long userId = SecurityUtils.resolveUserId(auth, request, jwtUtil);
        Announcement a = announcementService.create(
                req.title(),
                req.content(),
                req.priority(),
                req.targetRole(),
                userId
        );
        return ResponseEntity.ok(AnnouncementResponse.from(a));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'INSTRUCTOR')")
    public ResponseEntity<Map<String, String>> delete(
            @PathVariable Long id,
            Authentication auth,
            HttpServletRequest request) {
        Long userId = SecurityUtils.resolveUserId(auth, request, jwtUtil);
        boolean isAdmin = SecurityUtils.isAdmin(auth);
        announcementService.delete(id, userId, isAdmin);
        return ResponseEntity.ok(Map.of("message", "Deleted"));
    }
}
