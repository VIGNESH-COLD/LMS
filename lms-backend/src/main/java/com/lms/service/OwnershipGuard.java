package com.lms.service;

import com.lms.model.User;
import org.springframework.security.access.AccessDeniedException;

public final class OwnershipGuard {

    private OwnershipGuard() {
    }

    public static void requireAdminOrOwner(User owner, Long requesterId, boolean isAdmin, String message) {
        boolean isOwner = owner != null && requesterId != null && owner.getId().equals(requesterId);
        if (!isAdmin && !isOwner) {
            throw new AccessDeniedException(message);
        }
    }
}
