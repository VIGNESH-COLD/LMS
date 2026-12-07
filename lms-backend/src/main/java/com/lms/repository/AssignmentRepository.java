package com.lms.repository;

import com.lms.model.Assignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
    List<Assignment> findByCourseId(Long courseId);
    List<Assignment> findByCourseIdIn(List<Long> courseIds);

    @Query("SELECT a.course.id, COUNT(a) FROM Assignment a WHERE a.course.id IN :courseIds GROUP BY a.course.id")
    List<Object[]> countByCourseIds(@Param("courseIds") List<Long> courseIds);
}
