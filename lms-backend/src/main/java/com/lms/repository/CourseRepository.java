package com.lms.repository;

import com.lms.model.Course;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long> {
    @Override
    @EntityGraph(attributePaths = {"instructor"})
    List<Course> findAll();

    @Override
    @EntityGraph(attributePaths = {"instructor"})
    Optional<Course> findById(Long id);

    @EntityGraph(attributePaths = {"instructor"})
    List<Course> findByInstructorId(Long instructorId);

    @EntityGraph(attributePaths = {"instructor"})
    List<Course> findByTitleContainingIgnoreCase(String keyword);
}
