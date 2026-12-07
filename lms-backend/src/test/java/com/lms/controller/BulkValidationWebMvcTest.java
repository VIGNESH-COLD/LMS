package com.lms.controller;

import com.lms.config.AuthenticatedUser;
import com.lms.config.JwtAuthFilter;
import com.lms.config.JwtUtil;
import com.lms.config.SecurityConfig;
import com.lms.dto.BulkSyllabusRequest;
import com.lms.model.Course;
import com.lms.model.Role;
import com.lms.model.SyllabusItem;
import com.lms.repository.UserRepository;
import com.lms.service.AdminService;
import com.lms.service.SyllabusService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {SyllabusController.class, AdminController.class})
@Import({SecurityConfig.class, JwtAuthFilter.class, JwtUtil.class, GlobalExceptionHandler.class})
@ActiveProfiles("test")
class BulkValidationWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SyllabusService syllabusService;

    @MockitoBean
    private AdminService adminService;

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
    void syllabusBulk_nullItemElementOrBlankTopicOrEmptyList_returns400WithErrors() throws Exception {
        AuthenticatedUser instructor = authUser(5L, "prof@lms.edu", Role.INSTRUCTOR);

        mockMvc.perform(post("/api/syllabus/bulk")
                        .with(SecurityMockMvcRequestPostProcessors.user(instructor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"courseId":1,"items":[null]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors['items[0]']").value("Syllabus item must not be null"));

        mockMvc.perform(post("/api/syllabus/bulk")
                        .with(SecurityMockMvcRequestPostProcessors.user(instructor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"courseId":1,"items":[{"topic":"  ","description":"Desc","orderIndex":1}]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors['items[0].topic']").value("topic is required"));

        mockMvc.perform(post("/api/syllabus/bulk")
                        .with(SecurityMockMvcRequestPostProcessors.user(instructor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"courseId":1,"items":[]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.items").value("items must not be empty"));

        verifyNoInteractions(syllabusService);
    }

    @Test
    void syllabusBulk_validPayload_returns200AndMappedItems() throws Exception {
        AuthenticatedUser instructor = authUser(5L, "prof@lms.edu", Role.INSTRUCTOR);
        Course course = Course.builder().id(1L).title("Algorithms").build();
        SyllabusItem saved = SyllabusItem.builder()
                .id(10L)
                .course(course)
                .topic("Intro")
                .description("Basics")
                .orderIndex(1)
                .completed(false)
                .build();
        when(syllabusService.createBulk(any(BulkSyllabusRequest.class))).thenReturn(List.of(saved));

        mockMvc.perform(post("/api/syllabus/bulk")
                        .with(SecurityMockMvcRequestPostProcessors.user(instructor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"courseId":1,"items":[{"topic":"Intro","description":"Basics","orderIndex":1}]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].courseId").value(1))
                .andExpect(jsonPath("$[0].topic").value("Intro"));
    }

    @Test
    void adminEnrollBulk_nullStudentIdElementOrEmptyList_returns400WithErrors() throws Exception {
        AuthenticatedUser admin = authUser(1L, "admin@lms.edu", Role.ADMIN);

        mockMvc.perform(post("/api/admin/enroll-bulk")
                        .with(SecurityMockMvcRequestPostProcessors.user(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"courseId":1,"studentIds":[null]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors['studentIds[0]']").value("Student ID must not be null"));

        mockMvc.perform(post("/api/admin/enroll-bulk")
                        .with(SecurityMockMvcRequestPostProcessors.user(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"courseId":1,"studentIds":[]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.studentIds").value("studentIds is required"));

        verifyNoInteractions(adminService);
    }

    @Test
    void adminEnrollBulk_validPayloadAndRoleEnforcement() throws Exception {
        AuthenticatedUser admin = authUser(1L, "admin@lms.edu", Role.ADMIN);
        AuthenticatedUser instructor = authUser(5L, "prof@lms.edu", Role.INSTRUCTOR);

        mockMvc.perform(post("/api/admin/enroll-bulk")
                        .with(SecurityMockMvcRequestPostProcessors.user(instructor))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"courseId":1,"studentIds":[10,11]}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/admin/enroll-bulk")
                        .with(SecurityMockMvcRequestPostProcessors.user(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"courseId":1,"studentIds":[10,11]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Students enrolled successfully"));

        verify(adminService).bulkEnrollStudents(1L, List.of(10L, 11L));
    }
}
