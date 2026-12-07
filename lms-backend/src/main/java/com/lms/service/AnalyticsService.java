package com.lms.service;

import com.lms.dto.AnalyticsResponse;
import com.lms.model.*;
import com.lms.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final QuizRepository quizRepository;
    private final AssignmentRepository assignmentRepository;
    private final SubmissionRepository submissionRepository;

    public AnalyticsResponse getInstructorAnalytics(Long instructorId) {
        List<Course> courses = courseRepository.findByInstructorId(instructorId);
        if (courses.isEmpty()) {
            return AnalyticsResponse.builder()
                    .totalCourses(0)
                    .totalStudents(0)
                    .totalQuizzes(0)
                    .totalAssignments(0)
                    .averageScore(0)
                    .courseAnalytics(Collections.emptyList())
                    .build();
        }

        List<Long> courseIds = courses.stream().map(Course::getId).collect(Collectors.toList());

        Map<Long, Integer> enrolledCounts = enrollmentRepository.countByCourseIds(courseIds).stream()
                .collect(Collectors.toMap(
                        row -> (Long) row[0],
                        row -> ((Number) row[1]).intValue(),
                        Integer::sum
                ));

        Map<Long, Integer> assignmentCounts = assignmentRepository.countByCourseIds(courseIds).stream()
                .collect(Collectors.toMap(
                        row -> (Long) row[0],
                        row -> ((Number) row[1]).intValue(),
                        Integer::sum
                ));

        List<Quiz> allQuizzes = quizRepository.findByCourseIdIn(courseIds);
        Map<Long, List<Quiz>> quizzesByCourse = allQuizzes.stream()
                .collect(Collectors.groupingBy(q -> q.getCourse().getId()));

        List<Long> quizIds = allQuizzes.stream().map(Quiz::getId).collect(Collectors.toList());
        Map<Long, List<Submission>> submissionsByQuiz = quizIds.isEmpty()
                ? Collections.emptyMap()
                : submissionRepository.findByQuizIdIn(quizIds).stream()
                        .collect(Collectors.groupingBy(s -> s.getQuiz().getId()));

        int totalStudents = 0;
        int totalQuizzes = 0;
        int totalAssignments = 0;

        List<AnalyticsResponse.CourseAnalytics> courseAnalytics = courses.stream()
                .map(course -> {
                    int enrolled = enrolledCounts.getOrDefault(course.getId(), 0);
                    List<Quiz> quizzes = quizzesByCourse.getOrDefault(course.getId(), Collections.emptyList());
                    int assignmentCount = assignmentCounts.getOrDefault(course.getId(), 0);

                    double avgQuizScore = 0;
                    int totalSubmissions = 0;
                    double totalScores = 0;

                    for (Quiz quiz : quizzes) {
                        List<Submission> submissions = submissionsByQuiz.getOrDefault(quiz.getId(), Collections.emptyList());
                        for (Submission s : submissions) {
                            if (s.getGraded() != null && s.getGraded() && s.getScore() != null && s.getTotalMarks() != null && s.getTotalMarks() > 0) {
                                totalScores += (double) s.getScore() / s.getTotalMarks() * 100;
                                totalSubmissions++;
                            }
                        }
                    }

                    if (totalSubmissions > 0) {
                        avgQuizScore = totalScores / totalSubmissions;
                    }

                    return AnalyticsResponse.CourseAnalytics.builder()
                            .courseId(course.getId())
                            .courseTitle(course.getTitle())
                            .enrolledStudents(enrolled)
                            .quizCount(quizzes.size())
                            .assignmentCount(assignmentCount)
                            .averageQuizScore(Math.round(avgQuizScore * 100.0) / 100.0)
                            .build();
                })
                .collect(Collectors.toList());

        for (var ca : courseAnalytics) {
            totalStudents += ca.getEnrolledStudents();
            totalQuizzes += ca.getQuizCount();
            totalAssignments += ca.getAssignmentCount();
        }

        double overallAvg = courseAnalytics.stream()
                .mapToDouble(AnalyticsResponse.CourseAnalytics::getAverageQuizScore)
                .average()
                .orElse(0);

        return AnalyticsResponse.builder()
                .totalCourses(courses.size())
                .totalStudents(totalStudents)
                .totalQuizzes(totalQuizzes)
                .totalAssignments(totalAssignments)
                .averageScore(Math.round(overallAvg * 100.0) / 100.0)
                .courseAnalytics(courseAnalytics)
                .build();
    }

    public AnalyticsResponse getStudentAnalytics(Long studentId) {
        List<Enrollment> enrollments = enrollmentRepository.findByStudentId(studentId);

        List<Submission> quizSubmissions = submissionRepository.findByStudentIdAndQuizIsNotNull(studentId);
        List<Submission> assignmentSubmissions = submissionRepository.findByStudentIdAndAssignmentIsNotNull(studentId);

        double totalScorePercentage = 0;
        int gradedCount = 0;

        for (Submission s : quizSubmissions) {
            if (s.getGraded() != null && s.getGraded() && s.getScore() != null && s.getTotalMarks() != null && s.getTotalMarks() > 0) {
                totalScorePercentage += (double) s.getScore() / s.getTotalMarks() * 100;
                gradedCount++;
            }
        }
        for (Submission s : assignmentSubmissions) {
            if (s.getGraded() != null && s.getGraded() && s.getScore() != null && s.getTotalMarks() != null && s.getTotalMarks() > 0) {
                totalScorePercentage += (double) s.getScore() / s.getTotalMarks() * 100;
                gradedCount++;
            }
        }

        double avgScore = gradedCount > 0 ? totalScorePercentage / gradedCount : 0;

        return AnalyticsResponse.builder()
                .totalCourses(enrollments.size())
                .totalQuizzes(quizSubmissions.size())
                .totalAssignments(assignmentSubmissions.size())
                .averageScore(Math.round(avgScore * 100.0) / 100.0)
                .build();
    }
}
