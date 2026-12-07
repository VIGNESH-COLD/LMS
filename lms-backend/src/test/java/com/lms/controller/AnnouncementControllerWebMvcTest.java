package com.lms.controller;

import com.lms.config.AuthenticatedUser;
import com.lms.config.JwtAuthFilter;
import com.lms.config.JwtUtil;
import com.lms.config.SecurityConfig;
import com.lms.model.Announcement;
import com.lms.model.Role;
import com.lms.model.User;
import com.lms.repository.UserRepository;
import com.lms.service.AnnouncementService;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = AnnouncementController.class)
@Import({SecurityConfig.class, JwtAuthFilter.class, JwtUtil.class, GlobalExceptionHandler.class})
@ActiveProfiles("test")
class AnnouncementControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtUtil jwtUtil;

    @MockitoBean
    private AnnouncementService announcementService;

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
    void getAll_isPublicAndIncludesCreatedById() throws Exception {
        User author = User.builder().id(9L).name("Prof. Ada").role(Role.INSTRUCTOR).build();
        Announcement a = Announcement.builder()
                .id(1L)
                .title("Exam Schedule")
                .content("Midterms start Monday")
                .priority("HIGH")
                .targetRole("STUDENT")
                .createdBy(author)
                .createdAt(LocalDateTime.of(2026, 12, 1, 9, 0))
                .build();
        when(announcementService.getAll()).thenReturn(List.of(a));

        mockMvc.perform(get("/api/announcements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].title").value("Exam Schedule"))
                .andExpect(jsonPath("$[0].createdBy").value("Prof. Ada"))
                .andExpect(jsonPath("$[0].createdById").value(9));
    }

    @Test
    void getForRole_normalizesRoleAndRejectsInvalidRole() throws Exception {
        when(announcementService.getForRole("STUDENT")).thenReturn(List.of());

        mockMvc.perform(get("/api/announcements/role/student"))
                .andExpect(status().isOk());
        verify(announcementService).getForRole("STUDENT");

        mockMvc.perform(get("/api/announcements/role/admin"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void createAndDelete_unauthenticatedOrStudent_returnsForbidden() throws Exception {
        String validJson = """
                {"title":"Notice","content":"Details","priority":"HIGH","targetRole":"ALL"}
                """;

        mockMvc.perform(post("/api/announcements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/announcements/1"))
                .andExpect(status().isForbidden());

        AuthenticatedUser student = authUser(3L, "stu@lms.edu", Role.STUDENT);

        mockMvc.perform(post("/api/announcements")
                        .with(SecurityMockMvcRequestPostProcessors.user(student))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJson))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/announcements/1")
                        .with(SecurityMockMvcRequestPostProcessors.user(student)))
                .andExpect(status().isForbidden());

        verifyNoInteractions(announcementService);
    }

    @Test
    void create_blankFieldsOrInvalidEnums_returnsBadRequest() throws Exception {
        AuthenticatedUser instructor = authUser(5L, "prof@lms.edu", Role.INSTRUCTOR);

        mockMvc.perform(post("/api/announcements")
                        .with(SecurityMockMvcRequestPostProcessors.user(instructor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"  ","content":"","priority":"HIGH","targetRole":"ALL"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.content").exists());

        mockMvc.perform(post("/api/announcements")
                        .with(SecurityMockMvcRequestPostProcessors.user(instructor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Notice","content":"Body","priority":"URGENT","targetRole":"ADMIN"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.priority").exists())
                .andExpect(jsonPath("$.errors.targetRole").exists());

        verifyNoInteractions(announcementService);
    }

    @Test
    void create_explicitJsonNullOptionalFields_defaultsAndReturnsCreatedById() throws Exception {
        AuthenticatedUser instructor = authUser(11L, "prof@lms.edu", Role.INSTRUCTOR);
        User creator = User.builder().id(11L).name("Prof. Grace").role(Role.INSTRUCTOR).build();
        Announcement saved = Announcement.builder()
                .id(100L)
                .title("Lab Update")
                .content("Bring laptops")
                .priority("MEDIUM")
                .targetRole("ALL")
                .createdBy(creator)
                .createdAt(LocalDateTime.of(2026, 12, 7, 10, 0))
                .build();

        when(announcementService.create("Lab Update", "Bring laptops", "MEDIUM", "ALL", 11L))
                .thenReturn(saved);

        mockMvc.perform(post("/api/announcements")
                        .with(SecurityMockMvcRequestPostProcessors.user(instructor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":" Lab Update ","content":" Bring laptops ","priority":null,"targetRole":null}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(100))
                .andExpect(jsonPath("$.priority").value("MEDIUM"))
                .andExpect(jsonPath("$.targetRole").value("ALL"))
                .andExpect(jsonPath("$.createdBy").value("Prof. Grace"))
                .andExpect(jsonPath("$.createdById").value(11));
    }

    @Test
    void create_withSignedBearerToken_authenticatesThroughJwtFilter() throws Exception {
        User dbUser = User.builder()
                .id(22L)
                .name("Dr. Turing")
                .email("turing@lms.edu")
                .password("encoded")
                .role(Role.INSTRUCTOR)
                .build();
        when(userRepository.findByEmail("turing@lms.edu")).thenReturn(Optional.of(dbUser));

        Announcement saved = Announcement.builder()
                .id(200L)
                .title("Seminar")
                .content("Room 101")
                .priority("LOW")
                .targetRole("INSTRUCTOR")
                .createdBy(dbUser)
                .createdAt(LocalDateTime.now())
                .build();
        when(announcementService.create("Seminar", "Room 101", "LOW", "INSTRUCTOR", 22L))
                .thenReturn(saved);

        String token = jwtUtil.generateToken("turing@lms.edu", "INSTRUCTOR", 22L);

        mockMvc.perform(post("/api/announcements")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Seminar","content":"Room 101","priority":"low","targetRole":"instructor"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.createdById").value(22))
                .andExpect(jsonPath("$.priority").value("LOW"))
                .andExpect(jsonPath("$.targetRole").value("INSTRUCTOR"));
    }

    @Test
    void delete_delegatesWithResolvedUserIdAndIsAdmin_andMapsAccessDeniedToForbidden() throws Exception {
        AuthenticatedUser instructor = authUser(5L, "prof@lms.edu", Role.INSTRUCTOR);
        AuthenticatedUser admin = authUser(1L, "admin@lms.edu", Role.ADMIN);

        mockMvc.perform(delete("/api/announcements/42")
                        .with(SecurityMockMvcRequestPostProcessors.user(instructor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Deleted"));
        verify(announcementService).delete(42L, 5L, false);

        mockMvc.perform(delete("/api/announcements/42")
                        .with(SecurityMockMvcRequestPostProcessors.user(admin)))
                .andExpect(status().isOk());
        verify(announcementService).delete(42L, 1L, true);

        doThrow(new AccessDeniedException("Only admins or the creator can delete this announcement"))
                .when(announcementService).delete(eq(99L), eq(5L), eq(false));

        mockMvc.perform(delete("/api/announcements/99")
                        .with(SecurityMockMvcRequestPostProcessors.user(instructor)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }
}
