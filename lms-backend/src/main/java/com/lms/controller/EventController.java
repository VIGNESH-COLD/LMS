package com.lms.controller;

import com.lms.config.JwtUtil;
import com.lms.config.SecurityUtils;
import com.lms.dto.EventRequest;
import com.lms.dto.EventResponse;
import com.lms.model.Event;
import com.lms.service.EventService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;
    private final JwtUtil jwtUtil;

    @GetMapping
    public ResponseEntity<List<EventResponse>> getAll() {
        return ResponseEntity.ok(eventService.getAll().stream().map(EventResponse::from).toList());
    }

    @GetMapping("/upcoming")
    public ResponseEntity<List<EventResponse>> getUpcoming() {
        return ResponseEntity.ok(eventService.getUpcoming().stream().map(EventResponse::from).toList());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'INSTRUCTOR')")
    public ResponseEntity<EventResponse> create(
            @Valid @RequestBody EventRequest req,
            Authentication auth,
            HttpServletRequest request) {
        Long userId = SecurityUtils.resolveUserId(auth, request, jwtUtil);
        Event event = eventService.create(
                req.title(),
                req.description(),
                req.parsedEventDate(),
                req.location(),
                req.type(),
                userId
        );
        return ResponseEntity.ok(EventResponse.from(event));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'INSTRUCTOR')")
    public ResponseEntity<Map<String, String>> delete(
            @PathVariable Long id,
            Authentication auth,
            HttpServletRequest request) {
        Long userId = SecurityUtils.resolveUserId(auth, request, jwtUtil);
        boolean isAdmin = SecurityUtils.isAdmin(auth);
        eventService.delete(id, userId, isAdmin);
        return ResponseEntity.ok(Map.of("message", "Deleted"));
    }
}
