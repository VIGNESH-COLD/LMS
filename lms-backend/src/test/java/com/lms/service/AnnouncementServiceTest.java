package com.lms.service;

import com.lms.model.Announcement;
import com.lms.model.Role;
import com.lms.model.User;
import com.lms.repository.AnnouncementRepository;
import com.lms.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnnouncementServiceTest {

    @Mock
    private AnnouncementRepository announcementRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AnnouncementService announcementService;

    @Test
    void delete_asOwner_deletesWithoutLookingUpRequester() {
        User owner = User.builder().id(10L).role(Role.INSTRUCTOR).build();
        Announcement announcement = Announcement.builder().id(1L).title("T").createdBy(owner).build();
        when(announcementRepository.findById(1L)).thenReturn(Optional.of(announcement));

        announcementService.delete(1L, 10L, false);

        verify(announcementRepository).delete(announcement);
        verify(userRepository, never()).findById(any());
    }

    @Test
    void delete_asAdmin_deletesForeignAndLegacyNullOwnerAnnouncements() {
        User other = User.builder().id(99L).role(Role.INSTRUCTOR).build();
        Announcement foreign = Announcement.builder().id(2L).title("Foreign").createdBy(other).build();
        Announcement legacy = Announcement.builder().id(3L).title("Legacy").createdBy(null).build();

        when(announcementRepository.findById(2L)).thenReturn(Optional.of(foreign));
        when(announcementRepository.findById(3L)).thenReturn(Optional.of(legacy));

        announcementService.delete(2L, 1L, true);
        announcementService.delete(3L, 1L, true);

        verify(announcementRepository).delete(foreign);
        verify(announcementRepository).delete(legacy);
        verify(userRepository, never()).findById(any());
    }

    @Test
    void delete_asNonOwnerInstructor_throwsAccessDeniedAndNeverDeletes() {
        User owner = User.builder().id(10L).role(Role.INSTRUCTOR).build();
        Announcement announcement = Announcement.builder().id(4L).title("Protected").createdBy(owner).build();
        Announcement legacy = Announcement.builder().id(5L).title("Legacy").createdBy(null).build();

        when(announcementRepository.findById(4L)).thenReturn(Optional.of(announcement));
        when(announcementRepository.findById(5L)).thenReturn(Optional.of(legacy));

        assertThrows(AccessDeniedException.class, () -> announcementService.delete(4L, 20L, false));
        assertThrows(AccessDeniedException.class, () -> announcementService.delete(5L, 20L, false));

        verify(announcementRepository, never()).delete(any());
        verify(userRepository, never()).findById(any());
    }
}
