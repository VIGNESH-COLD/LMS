package com.lms.repository;

import com.lms.model.Enrollment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    List<Enrollment> findByStudentId(Long studentId);
    List<Enrollment> findByCourseId(Long courseId);
    Optional<Enrollment> findByStudentIdAndCourseId(Long studentId, Long courseId);
    boolean existsByStudentIdAndCourseId(Long studentId, Long courseId);
    long countByCourseId(Long courseId);

    @Query("SELECT e.course.id AS courseId, COUNT(e) AS count FROM Enrollment e WHERE e.course.id IN :courseIds GROUP BY e.course.id")
    List<CourseCount> countByCourseIds(@Param("courseIds") List<Long> courseIds);

    @Query("SELECT e.student.id FROM Enrollment e WHERE e.course.id = :courseId")
    List<Long> findStudentIdsByCourseId(@Param("courseId") Long courseId);

    @EntityGraph(attributePaths = {"course", "course.instructor"})
    @Query("SELECT e FROM Enrollment e WHERE e.student.id = :studentId")
    List<Enrollment> findByStudentIdWithCourse(@Param("studentId") Long studentId);
}
