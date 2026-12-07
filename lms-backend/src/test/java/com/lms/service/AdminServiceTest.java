package com.lms.service;

import com.lms.model.*;
import com.lms.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private CourseRepository courseRepository;
    @Mock private AssignmentRepository assignmentRepository;
    @Mock private SubmissionRepository submissionRepository;
    @Mock private EnrollmentRepository enrollmentRepository;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks private AdminService adminService;

    @Test
    void getSystemStats_usesCountByRoleQueries() {
        when(userRepository.count()).thenReturn(15L);
        when(userRepository.countByRole(Role.STUDENT)).thenReturn(10L);
        when(userRepository.countByRole(Role.INSTRUCTOR)).thenReturn(4L);
        when(courseRepository.count()).thenReturn(6L);
        when(assignmentRepository.count()).thenReturn(12L);
        when(submissionRepository.count()).thenReturn(30L);

        Map<String, Object> stats = adminService.getSystemStats();

        assertEquals(15L, stats.get("totalUsers"));
        assertEquals(10L, stats.get("totalStudents"));
        assertEquals(4L, stats.get("totalInstructors"));
        assertEquals(6L, stats.get("totalCourses"));
        verify(userRepository, never()).findByRole(any());
    }

    @Test
    void bulkEnrollStudents_skipsExistingAndDuplicates_andSavesBatch() {
        Course course = Course.builder().id(1L).title("Java").build();
        User s2 = User.builder().id(2L).name("Student 2").role(Role.STUDENT).build();
        User s3 = User.builder().id(3L).name("Student 3").role(Role.STUDENT).build();

        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(enrollmentRepository.findStudentIdsByCourseId(1L)).thenReturn(List.of(1L));
        when(userRepository.findAllById(List.of(2L, 3L))).thenReturn(List.of(s2, s3));

        adminService.bulkEnrollStudents(1L, Arrays.asList(1L, 2L, 2L, 3L, null));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Enrollment>> captor = ArgumentCaptor.forClass(List.class);
        verify(enrollmentRepository).saveAll(captor.capture());
        assertEquals(2, captor.getValue().size());
    }

    @Test
    void bulkEnrollStudents_skipsNonStudents() {
        Course course = Course.builder().id(1L).title("Java").build();
        User student = User.builder().id(2L).name("Student 2").role(Role.STUDENT).build();
        User instructor = User.builder().id(3L).name("Prof 3").role(Role.INSTRUCTOR).build();

        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(enrollmentRepository.findStudentIdsByCourseId(1L)).thenReturn(List.of());
        when(userRepository.findAllById(List.of(2L, 3L))).thenReturn(List.of(student, instructor));

        adminService.bulkEnrollStudents(1L, List.of(2L, 3L));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Enrollment>> captor = ArgumentCaptor.forClass(List.class);
        verify(enrollmentRepository).saveAll(captor.capture());
        assertEquals(1, captor.getValue().size());
        assertEquals(2L, captor.getValue().get(0).getStudent().getId());
    }

    @Test
    void bulkEnrollStudents_emptyInput_doesNothing() {
        adminService.bulkEnrollStudents(1L, Collections.emptyList());
        adminService.bulkEnrollStudents(1L, null);
        verifyNoInteractions(courseRepository, enrollmentRepository, userRepository);
    }
}
