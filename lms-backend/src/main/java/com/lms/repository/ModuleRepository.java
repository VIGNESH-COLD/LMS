package com.lms.repository;

import com.lms.model.Module;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ModuleRepository extends JpaRepository<Module, Long> {
    List<Module> findByCourseIdOrderByOrderIndexAsc(Long courseId);

    @Query("SELECT m.course.id AS courseId, COUNT(m) AS count FROM Module m WHERE m.course.id IN :courseIds GROUP BY m.course.id")
    List<CourseCount> countByCourseIds(@Param("courseIds") List<Long> courseIds);
}
