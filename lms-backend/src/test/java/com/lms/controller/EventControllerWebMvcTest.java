package com.lms.controller;

import com.lms.config.AuthenticatedUser;
import com.lms.config.JwtAuthFilter;
import com.lms.config.JwtUtil;
import com.lms.config.SecurityConfig;
import com.lms.model.Event;
import com.lms.model.Role;
import com.lms.model.User;
import com.lms.repository.UserRepository;
import com.lms.service.EventService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = EventController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, JwtUtil.class, GlobalExceptionHandler.class})
@ActiveProfiles("test")
class EventControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtil jwtUtil;

    @MockitoBean
    private EventService eventService;

    @MockitoBean
    private UserRepository userRepository;

    private static AuthenticatedUser authUser(Long id, String email, Role role) {
        return new AuthenticatedUser(
                id,
                email,
                "encoded",
                role,
                List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))
        );
    }

    @Test
    void getEndpoints_arePublicAndReturnCreatedById() throws Exception {
        User organizer = User.builder().id(8L).name("Admin User").role(Role.ADMIN).build();
        Event e = Event.builder()
                .id(1L)
                .title("Tech Fest")
                .description("Annual fest")
                .eventDate(LocalDateTime.of(2026, 12, 20, 10, 0))
                .location("Auditorium")
                .type("CULTURAL")
                .createdBy(organizer)
                .build();
        when(eventService.getAll()).thenReturn(List.of(e));
        when(eventService.getUpcoming()).thenReturn(List.of(e));

        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].createdBy").value("Admin User"))
                .andExpect(jsonPath("$[0].createdById").value(8));

        mockMvc.perform(get("/api/events/upcoming"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Tech Fest"));
    }

    @Test
    void createAndDelete_unauthenticatedOrStudent_returnsForbidden() throws Exception {
        String validJson = """
                {"title":"Workshop","eventDate":"2026-12-20T10:00"}
                """;

        mockMvc.perform(post("/api/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/events/5"))
                .andExpect(status().isForbidden());

        AuthenticatedUser student = authUser(3L, "stu@lms.edu", Role.STUDENT);

        mockMvc.perform(post("/api/events")
                        .with(SecurityMockMvcRequestPostProcessors.user(student))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/events/5")
                        .with(SecurityMockMvcRequestPostProcessors.user(student)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(eventService);
    }

    @Test
    void create_blankRequiredFieldsOrMalformedDate_returnsBadRequest() throws Exception {
        AuthenticatedUser instructor = authUser(5L, "prof@lms.edu", Role.INSTRUCTOR);

        mockMvc.perform(post("/api/events")
                        .with(SecurityMockMvcRequestPostProcessors.user(instructor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"  ","eventDate":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.eventDate").exists());

        mockMvc.perform(post("/api/events")
                        .with(SecurityMockMvcRequestPostProcessors.user(instructor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Hackathon","eventDate":"20-12-2026"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Invalid eventDate format"));

        verifyNoInteractions(eventService);
    }

    @Test
    void create_explicitJsonNullOptionalFieldsAndDateOnly_defaultsAndReturnsCreatedById() throws Exception {
        AuthenticatedUser instructor = authUser(12L, "prof@lms.edu", Role.INSTRUCTOR);
        User creator = User.builder().id(12L).name("Dr. Hopper").role(Role.INSTRUCTOR).build();
        LocalDateTime expectedDate = LocalDateTime.of(2026, 12, 20, 0, 0);

        Event saved = Event.builder()
                .id(55L)
                .title("Orientation")
                .description("")
                .eventDate(expectedDate)
                .location("")
                .type("EVENT")
                .createdBy(creator)
                .build();

        when(eventService.create("Orientation", "", expectedDate, "", "EVENT", 12L))
                .thenReturn(saved);

        mockMvc.perform(post("/api/events")
                        .with(SecurityMockMvcRequestPostProcessors.user(instructor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":" Orientation ","description":null,"eventDate":"2026-12-20","location":null,"type":null}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(55))
                .andExpect(jsonPath("$.type").value("EVENT"))
                .andExpect(jsonPath("$.description").value(""))
                .andExpect(jsonPath("$.location").value(""))
                .andExpect(jsonPath("$.createdById").value(12));
    }

    @Test
    void create_withSignedBearerTokenAndDatetimeLocal_succeeds() throws Exception {
        User admin = User.builder()
                .id(1L)
                .name("System Admin")
                .email("admin@lms.edu")
                .password("encoded")
                .role(Role.ADMIN)
                .build();
        when(userRepository.findByEmail("admin@lms.edu")).thenReturn(Optional.of(admin));

        LocalDateTime dt = LocalDateTime.of(2026, 12, 25, 14, 30);
        Event saved = Event.builder()
                .id(77L)
                .title("Convocation")
                .description("Main Hall")
                .eventDate(dt)
                .location("Hall A")
                .type("SEMINAR")
                .createdBy(admin)
                .build();
        when(eventService.create("Convocation", "Main Hall", dt, "Hall A", "SEMINAR", 1L))
                .thenReturn(saved);

        String token = jwtUtil.generateToken("admin@lms.edu", "ADMIN", 1L);

        mockMvc.perform(post("/api/events")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Convocation","description":"Main Hall","eventDate":"2026-12-25T14:30","location":"Hall A","type":"seminar"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.createdById").value(1))
                .andExpect(jsonPath("$.type").value("SEMINAR"));
    }

    @Test
    void delete_delegatesWithResolvedUserIdAndIsAdmin() throws Exception {
        AuthenticatedUser instructor = authUser(5L, "prof@lms.edu", Role.INSTRUCTOR);
        AuthenticatedUser admin = authUser(1L, "admin@lms.edu", Role.ADMIN);

        mockMvc.perform(delete("/api/events/7")
                        .with(SecurityMockMvcRequestPostProcessors.user(instructor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Deleted"));
        verify(eventService).delete(7L, 5L, false);

        mockMvc.perform(delete("/api/events/7")
                        .with(SecurityMockMvcRequestPostProcessors.user(admin)))
                .andExpect(status().isOk());
        verify(eventService).delete(7L, 1L, true);

        doThrow(new AccessDeniedException("Only admins or the creator can delete this event"))
                .when(eventService).delete(eq(8L), eq(5L), eq(false));

        mockMvc.perform(delete("/api/events/8")
                        .with(SecurityMockMvcRequestPostProcessors.user(instructor)))
                .andExpect(status().isForbidden());
    }
}
