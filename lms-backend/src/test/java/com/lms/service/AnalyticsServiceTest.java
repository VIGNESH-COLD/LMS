package com.lms.service;

import com.lms.dto.AnalyticsResponse;
import com.lms.model.Course;
import com.lms.model.Quiz;
import com.lms.model.Submission;
import com.lms.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock private CourseRepository courseRepository;
    @Mock private EnrollmentRepository enrollmentRepository;
    @Mock private QuizRepository quizRepository;
    @Mock private AssignmentRepository assignmentRepository;
    @Mock private SubmissionRepository submissionRepository;

    @InjectMocks private AnalyticsService analyticsService;

    @Test
    void getInstructorAnalytics_returnsZerosWhenNoCourses() {
        when(courseRepository.findByInstructorId(1L)).thenReturn(List.of());

        AnalyticsResponse res = analyticsService.getInstructorAnalytics(1L);

        assertEquals(0, res.getTotalCourses());
        assertEquals(0, res.getTotalStudents());
        assertEquals(0, res.getTotalQuizzes());
        assertEquals(0, res.getTotalAssignments());
        assertEquals(0.0, res.getAverageScore());
        assertTrue(res.getCourseAnalytics().isEmpty());
        verify(enrollmentRepository, never()).countByCourseIds(anyList());
        verify(quizRepository, never()).findByCourseIdIn(anyList());
    }

    @Test
    void getInstructorAnalytics_batchesQueriesAndComputesScores() {
        Course c1 = Course.builder().id(10L).title("DBMS").build();
        Course c2 = Course.builder().id(20L).title("OS").build();
        Quiz q1 = Quiz.builder().id(100L).course(c1).title("Quiz 1").build();
        Submission s1 = Submission.builder().id(1000L).quiz(q1).graded(true).score(8).totalMarks(10).build();
        Submission s2 = Submission.builder().id(1001L).quiz(q1).graded(true).score(6).totalMarks(10).build();

        when(courseRepository.findByInstructorId(1L)).thenReturn(List.of(c1, c2));
        when(enrollmentRepository.countByCourseIds(List.of(10L, 20L)))
                .thenReturn(List.of(courseCount(10L, 25L), courseCount(20L, 15L)));
        when(assignmentRepository.countByCourseIds(List.of(10L, 20L)))
                .thenReturn(List.of(courseCount(10L, 2L)));
        when(quizRepository.findByCourseIdIn(List.of(10L, 20L))).thenReturn(List.of(q1));
        when(submissionRepository.findByQuizIdIn(List.of(100L))).thenReturn(List.of(s1, s2));

        AnalyticsResponse res = analyticsService.getInstructorAnalytics(1L);

        assertEquals(2, res.getTotalCourses());
        assertEquals(40, res.getTotalStudents());
        assertEquals(1, res.getTotalQuizzes());
        assertEquals(2, res.getTotalAssignments());
        assertEquals(35.0, res.getAverageScore()); // avg of 70.0 and 0.0
        assertEquals(70.0, res.getCourseAnalytics().get(0).getAverageQuizScore());
        assertEquals(0.0, res.getCourseAnalytics().get(1).getAverageQuizScore());
        verify(enrollmentRepository, times(1)).countByCourseIds(anyList());
        verify(quizRepository, times(1)).findByCourseIdIn(anyList());
        verify(assignmentRepository, times(1)).countByCourseIds(anyList());
        verify(submissionRepository, times(1)).findByQuizIdIn(anyList());
        verify(enrollmentRepository, never()).countByCourseId(any());
        verify(quizRepository, never()).findByCourseId(any());
        verify(assignmentRepository, never()).findByCourseId(any());
        verify(submissionRepository, never()).findByQuizId(any());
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
