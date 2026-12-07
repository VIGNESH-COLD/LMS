package com.lms.repository;

import com.lms.model.Timetable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface TimetableRepository extends JpaRepository<Timetable, Long> {
    List<Timetable> findByCourseId(Long courseId);
    List<Timetable> findByDayOfWeekOrderByStartTimeAsc(String dayOfWeek);

    @EntityGraph(attributePaths = {"course", "course.instructor", "section", "section.academicClass", "section.academicClass.department"})
    List<Timetable> findAllByOrderByDayOfWeekAscStartTimeAsc();

    @EntityGraph(attributePaths = {"course", "course.instructor", "section"})
    List<Timetable> findBySectionIdOrderByDayOfWeekAscStartTimeAsc(Long sectionId);

    @EntityGraph(attributePaths = {"course", "course.instructor", "section"})
    @Query("SELECT t FROM Timetable t WHERE t.course.instructor.id = :instructorId ORDER BY t.dayOfWeek ASC, t.startTime ASC")
    List<Timetable> findByInstructorIdOrderByDayAndTime(@Param("instructorId") Long instructorId);

    @EntityGraph(attributePaths = {"course", "course.instructor", "section", "section.academicClass", "section.academicClass.department"})
    @Query("SELECT t FROM Timetable t WHERE t.section.name = :sectionName AND t.section.academicClass.semester = :semester AND t.section.academicClass.department.name = :departmentName ORDER BY t.dayOfWeek ASC, t.startTime ASC")
    List<Timetable> findByStudentSectionOrderByDayAndTime(
            @Param("sectionName") String sectionName,
            @Param("semester") Integer semester,
            @Param("departmentName") String departmentName);
}
