package com.lms.service;

import com.lms.model.Event;
import com.lms.model.Role;
import com.lms.model.User;
import com.lms.repository.EventRepository;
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
class EventServiceTest {

    @Mock
    private EventRepository eventRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private EventService eventService;

    @Test
    void delete_asOwner_deletesWithoutLookingUpRequester() {
        User owner = User.builder().id(10L).role(Role.INSTRUCTOR).build();
        Event event = Event.builder().id(1L).title("Workshop").createdBy(owner).build();
        when(eventRepository.findById(1L)).thenReturn(Optional.of(event));

        eventService.delete(1L, 10L, false);

        verify(eventRepository).delete(event);
        verify(userRepository, never()).findById(any());
    }

    @Test
    void delete_asAdmin_deletesForeignAndLegacyNullOwnerEvents() {
        User other = User.builder().id(99L).role(Role.INSTRUCTOR).build();
        Event foreign = Event.builder().id(2L).title("Foreign").createdBy(other).build();
        Event legacy = Event.builder().id(3L).title("Legacy").createdBy(null).build();

        when(eventRepository.findById(2L)).thenReturn(Optional.of(foreign));
        when(eventRepository.findById(3L)).thenReturn(Optional.of(legacy));

        eventService.delete(2L, 1L, true);
        eventService.delete(3L, 1L, true);

        verify(eventRepository).delete(foreign);
        verify(eventRepository).delete(legacy);
        verify(userRepository, never()).findById(any());
    }

    @Test
    void delete_asNonOwnerInstructor_throwsAccessDeniedAndNeverDeletes() {
        User owner = User.builder().id(10L).role(Role.INSTRUCTOR).build();
        Event event = Event.builder().id(4L).title("Protected").createdBy(owner).build();
        Event legacy = Event.builder().id(5L).title("Legacy").createdBy(null).build();

        when(eventRepository.findById(4L)).thenReturn(Optional.of(event));
        when(eventRepository.findById(5L)).thenReturn(Optional.of(legacy));

        assertThrows(AccessDeniedException.class, () -> eventService.delete(4L, 20L, false));
        assertThrows(AccessDeniedException.class, () -> eventService.delete(5L, 20L, false));

        verify(eventRepository, never()).delete(any());
        verify(userRepository, never()).findById(any());
    }
}
