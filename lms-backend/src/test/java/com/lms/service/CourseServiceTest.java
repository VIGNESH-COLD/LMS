package com.lms.service;

import com.lms.dto.CourseResponse;
import com.lms.model.Course;
import com.lms.model.Enrollment;
import com.lms.model.User;
import com.lms.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CourseServiceTest {

    @Mock private CourseRepository courseRepository;
    @Mock private ModuleRepository moduleRepository;
    @Mock private MaterialRepository materialRepository;
    @Mock private UserRepository userRepository;
    @Mock private EnrollmentRepository enrollmentRepository;

    @InjectMocks private CourseService courseService;

    @Test
    void getAllCourses_batchesCountsInsteadOfPerCourseQueries() {
        User instructor = User.builder().id(10L).name("Dr. Smith").build();
        Course c1 = Course.builder().id(1L).title("Algorithms").description("Desc 1").instructor(instructor).build();
        Course c2 = Course.builder().id(2L).title("Databases").description("Desc 2").instructor(instructor).build();

        when(courseRepository.findAll()).thenReturn(List.of(c1, c2));
        when(moduleRepository.countByCourseIds(List.of(1L, 2L)))
                .thenReturn(List.of(courseCount(1L, 4L)));
        when(enrollmentRepository.countByCourseIds(List.of(1L, 2L)))
                .thenReturn(List.of(courseCount(1L, 25L), courseCount(2L, 12L)));

        List<CourseResponse> result = courseService.getAllCourses();

        assertEquals(2, result.size());
        assertEquals(4, result.get(0).getModuleCount());
        assertEquals(25, result.get(0).getStudentCount());
        assertEquals(0, result.get(1).getModuleCount());
        assertEquals(12, result.get(1).getStudentCount());
        assertEquals("Dr. Smith", result.get(0).getInstructorName());

        verify(moduleRepository, times(1)).countByCourseIds(List.of(1L, 2L));
        verify(enrollmentRepository, times(1)).countByCourseIds(List.of(1L, 2L));
        verify(enrollmentRepository, never()).countByCourseId(anyLong());
    }

    @Test
    void getAllCourses_emptyList_skipsCountQueries() {
        when(courseRepository.findAll()).thenReturn(Collections.emptyList());

        List<CourseResponse> result = courseService.getAllCourses();

        assertTrue(result.isEmpty());
        verify(moduleRepository, never()).countByCourseIds(anyList());
        verify(enrollmentRepository, never()).countByCourseIds(anyList());
    }

    @Test
    void getEnrolledCourses_mapsCoursesAndBatchesCounts() {
        User instructor = User.builder().id(10L).name("Prof. Lee").build();
        Course c1 = Course.builder().id(5L).title("OS").instructor(instructor).build();
        Enrollment e1 = Enrollment.builder().id(100L).course(c1).build();
        Enrollment eNull = Enrollment.builder().id(101L).course(null).build();

        when(enrollmentRepository.findByStudentIdWithCourse(7L)).thenReturn(List.of(e1, eNull));
        when(moduleRepository.countByCourseIds(List.of(5L)))
                .thenReturn(List.of(courseCount(5L, 3L)));
        when(enrollmentRepository.countByCourseIds(List.of(5L)))
                .thenReturn(List.of(courseCount(5L, 40L)));

        List<CourseResponse> result = courseService.getEnrolledCourses(7L);

        assertEquals(1, result.size());
        assertEquals("OS", result.get(0).getTitle());
        assertEquals(3, result.get(0).getModuleCount());
        assertEquals(40, result.get(0).getStudentCount());
    }

    private static CourseCount courseCount(Long courseId, long count) {
        return new CourseCount() {
            @Override
            public Long getCourseId() {
                return courseId;
            }

            @Override
            public long getCount() {
                return count;
            }
        };
    }
}
