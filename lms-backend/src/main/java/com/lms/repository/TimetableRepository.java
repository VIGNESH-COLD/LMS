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
    @Query("SELECT t FROM Timetable t ORDER BY CASE UPPER(t.dayOfWeek) WHEN 'MONDAY' THEN 1 WHEN 'TUESDAY' THEN 2 WHEN 'WEDNESDAY' THEN 3 WHEN 'THURSDAY' THEN 4 WHEN 'FRIDAY' THEN 5 WHEN 'SATURDAY' THEN 6 WHEN 'SUNDAY' THEN 7 ELSE 8 END ASC, t.startTime ASC")
    List<Timetable> findAllByOrderByDayOfWeekAscStartTimeAsc();

    @EntityGraph(attributePaths = {"course", "course.instructor", "section"})
    @Query("SELECT t FROM Timetable t WHERE t.section.id = :sectionId ORDER BY CASE UPPER(t.dayOfWeek) WHEN 'MONDAY' THEN 1 WHEN 'TUESDAY' THEN 2 WHEN 'WEDNESDAY' THEN 3 WHEN 'THURSDAY' THEN 4 WHEN 'FRIDAY' THEN 5 WHEN 'SATURDAY' THEN 6 WHEN 'SUNDAY' THEN 7 ELSE 8 END ASC, t.startTime ASC")
    List<Timetable> findBySectionIdOrderByDayOfWeekAscStartTimeAsc(@Param("sectionId") Long sectionId);

    @EntityGraph(attributePaths = {"course", "course.instructor", "section"})
    @Query("SELECT t FROM Timetable t WHERE t.course.instructor.id = :instructorId ORDER BY CASE UPPER(t.dayOfWeek) WHEN 'MONDAY' THEN 1 WHEN 'TUESDAY' THEN 2 WHEN 'WEDNESDAY' THEN 3 WHEN 'THURSDAY' THEN 4 WHEN 'FRIDAY' THEN 5 WHEN 'SATURDAY' THEN 6 WHEN 'SUNDAY' THEN 7 ELSE 8 END ASC, t.startTime ASC")
    List<Timetable> findByInstructorIdOrderByDayAndTime(@Param("instructorId") Long instructorId);

    @EntityGraph(attributePaths = {"course", "course.instructor", "section", "section.academicClass", "section.academicClass.department"})
    @Query("SELECT t FROM Timetable t WHERE t.section.name = :sectionName AND t.section.academicClass.semester = :semester AND t.section.academicClass.department.name = :departmentName ORDER BY CASE UPPER(t.dayOfWeek) WHEN 'MONDAY' THEN 1 WHEN 'TUESDAY' THEN 2 WHEN 'WEDNESDAY' THEN 3 WHEN 'THURSDAY' THEN 4 WHEN 'FRIDAY' THEN 5 WHEN 'SATURDAY' THEN 6 WHEN 'SUNDAY' THEN 7 ELSE 8 END ASC, t.startTime ASC")
    List<Timetable> findByStudentSectionOrderByDayAndTime(
            @Param("sectionName") String sectionName,
            @Param("semester") Integer semester,
            @Param("departmentName") String departmentName);
}
