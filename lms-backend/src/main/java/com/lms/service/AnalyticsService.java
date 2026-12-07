package com.lms.service;

import com.lms.dto.AnalyticsResponse;
import com.lms.model.*;
import com.lms.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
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

        Map<Long, Integer> enrolledCounts = CourseCount.toIntMap(enrollmentRepository.countByCourseIds(courseIds));
        Map<Long, Integer> assignmentCounts = CourseCount.toIntMap(assignmentRepository.countByCourseIds(courseIds));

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
        double courseScoreSum = 0;

        List<AnalyticsResponse.CourseAnalytics> courseAnalytics = new ArrayList<>(courses.size());
        for (Course course : courses) {
            int enrolled = enrolledCounts.getOrDefault(course.getId(), 0);
            List<Quiz> quizzes = quizzesByCourse.getOrDefault(course.getId(), Collections.emptyList());
            int assignmentCount = assignmentCounts.getOrDefault(course.getId(), 0);

            int totalSubmissions = 0;
            double totalScores = 0;
            for (Quiz quiz : quizzes) {
                for (Submission s : submissionsByQuiz.getOrDefault(quiz.getId(), Collections.emptyList())) {
                    OptionalDouble pct = gradedPercentage(s);
                    if (pct.isPresent()) {
                        totalScores += pct.getAsDouble();
                        totalSubmissions++;
                    }
                }
            }

            double avgQuizScore = totalSubmissions > 0 ? round2(totalScores / totalSubmissions) : 0;
            courseAnalytics.add(AnalyticsResponse.CourseAnalytics.builder()
                    .courseId(course.getId())
                    .courseTitle(course.getTitle())
                    .enrolledStudents(enrolled)
                    .quizCount(quizzes.size())
                    .assignmentCount(assignmentCount)
                    .averageQuizScore(avgQuizScore)
                    .build());

            totalStudents += enrolled;
            totalQuizzes += quizzes.size();
            totalAssignments += assignmentCount;
            courseScoreSum += avgQuizScore;
        }

        double overallAvg = courseAnalytics.isEmpty() ? 0 : round2(courseScoreSum / courseAnalytics.size());

        return AnalyticsResponse.builder()
                .totalCourses(courses.size())
                .totalStudents(totalStudents)
                .totalQuizzes(totalQuizzes)
                .totalAssignments(totalAssignments)
                .averageScore(overallAvg)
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
            OptionalDouble pct = gradedPercentage(s);
            if (pct.isPresent()) {
                totalScorePercentage += pct.getAsDouble();
                gradedCount++;
            }
        }
        for (Submission s : assignmentSubmissions) {
            OptionalDouble pct = gradedPercentage(s);
            if (pct.isPresent()) {
                totalScorePercentage += pct.getAsDouble();
                gradedCount++;
            }
        }

        double avgScore = gradedCount > 0 ? round2(totalScorePercentage / gradedCount) : 0;

        return AnalyticsResponse.builder()
                .totalCourses(enrollments.size())
                .totalQuizzes(quizSubmissions.size())
                .totalAssignments(assignmentSubmissions.size())
                .averageScore(avgScore)
                .build();
    }

    private OptionalDouble gradedPercentage(Submission s) {
        if (Boolean.TRUE.equals(s.getGraded())
                && s.getScore() != null
                && s.getTotalMarks() != null
                && s.getTotalMarks() > 0) {
            return OptionalDouble.of((double) s.getScore() / s.getTotalMarks() * 100);
        }
        return OptionalDouble.empty();
    }

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
