package com.lms.repository;

import com.lms.model.*;
import com.lms.model.Module;
import jakarta.persistence.EntityManager;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class RepositoryJpaTest {

    @Autowired private EntityManager entityManager;
    @Autowired private UserRepository userRepository;
    @Autowired private CourseRepository courseRepository;
    @Autowired private ModuleRepository moduleRepository;
    @Autowired private AssignmentRepository assignmentRepository;
    @Autowired private EnrollmentRepository enrollmentRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private AcademicClassRepository academicClassRepository;
    @Autowired private SectionRepository sectionRepository;
    @Autowired private TimetableRepository timetableRepository;
    @Autowired private AnnouncementRepository announcementRepository;
    @Autowired private EventRepository eventRepository;

    private User persistUser(String name, String email, Role role) {
        return userRepository.save(User.builder()
                .name(name)
                .email(email)
                .password("encoded")
                .role(role)
                .build());
    }

    @Test
    void courseCountProjections_andEnrollmentEntityGraph_executeAgainstH2() {
        User instructor = persistUser("Dr. Smith", "smith@lms.edu", Role.INSTRUCTOR);
        User s1 = persistUser("Stu 1", "stu1@lms.edu", Role.STUDENT);
        User s2 = persistUser("Stu 2", "stu2@lms.edu", Role.STUDENT);

        Course c1 = courseRepository.save(Course.builder().title("Algorithms").instructor(instructor).build());
        Course c2 = courseRepository.save(Course.builder().title("Networks").instructor(instructor).build());

        moduleRepository.save(Module.builder().title("M1").orderIndex(1).course(c1).build());
        moduleRepository.save(Module.builder().title("M2").orderIndex(2).course(c1).build());
        moduleRepository.save(Module.builder().title("M3").orderIndex(1).course(c2).build());

        assignmentRepository.save(Assignment.builder().title("A1").course(c1).build());
        assignmentRepository.save(Assignment.builder().title("A2").course(c1).build());
        assignmentRepository.save(Assignment.builder().title("A3").course(c2).build());

        enrollmentRepository.save(Enrollment.builder().student(s1).course(c1).build());
        enrollmentRepository.save(Enrollment.builder().student(s2).course(c1).build());
        enrollmentRepository.save(Enrollment.builder().student(s1).course(c2).build());

        entityManager.flush();
        entityManager.clear();

        List<Long> courseIds = List.of(c1.getId(), c2.getId());
        Map<Long, Integer> moduleCounts = CourseCount.toIntMap(moduleRepository.countByCourseIds(courseIds));
        Map<Long, Integer> assignmentCounts = CourseCount.toIntMap(assignmentRepository.countByCourseIds(courseIds));
        Map<Long, Long> enrollmentCounts = CourseCount.toLongMap(enrollmentRepository.countByCourseIds(courseIds));

        assertEquals(2, moduleCounts.get(c1.getId()));
        assertEquals(1, moduleCounts.get(c2.getId()));
        assertEquals(2, assignmentCounts.get(c1.getId()));
        assertEquals(1, assignmentCounts.get(c2.getId()));
        assertEquals(2L, enrollmentCounts.get(c1.getId()));
        assertEquals(1L, enrollmentCounts.get(c2.getId()));

        List<Enrollment> s1Enrollments = enrollmentRepository.findByStudentIdWithCourse(s1.getId());
        assertEquals(2, s1Enrollments.size());
        for (Enrollment e : s1Enrollments) {
            assertTrue(Hibernate.isInitialized(e.getCourse()));
            assertTrue(Hibernate.isInitialized(e.getCourse().getInstructor()));
            assertEquals("Dr. Smith", e.getCourse().getInstructor().getName());
        }
    }

    @Test
    void timetableQueries_sortWeekdaysChronologicallyAndLoadEntityGraph() {
        User instructor = persistUser("Prof. Lee", "lee@lms.edu", Role.INSTRUCTOR);
        Course course = courseRepository.save(Course.builder().title("OS").instructor(instructor).build());

        Department dept = departmentRepository.save(Department.builder().name("CSE").build());
        AcademicClass ac = academicClassRepository.save(AcademicClass.builder()
                .department(dept)
                .batchYear(2026)
                .collegeYear(2)
                .semester(4)
                .build());
        Section section = sectionRepository.save(Section.builder().academicClass(ac).name("A").build());

        timetableRepository.save(Timetable.builder()
                .course(course).section(section).dayOfWeek("FRIDAY").startTime("09:00").endTime("10:00").room("R1").build());
        timetableRepository.save(Timetable.builder()
                .course(course).section(section).dayOfWeek("MONDAY").startTime("14:00").endTime("15:00").room("R2").build());
        timetableRepository.save(Timetable.builder()
                .course(course).section(section).dayOfWeek("WEDNESDAY").startTime("10:00").endTime("11:00").room("R3").build());
        timetableRepository.save(Timetable.builder()
                .course(course).section(section).dayOfWeek("MONDAY").startTime("09:00").endTime("10:00").room("R4").build());

        entityManager.flush();
        entityManager.clear();

        List<Timetable> all = timetableRepository.findAllByOrderByDayOfWeekAscStartTimeAsc();
        assertEquals(List.of("MONDAY", "MONDAY", "WEDNESDAY", "FRIDAY"),
                all.stream().map(Timetable::getDayOfWeek).toList());
        assertEquals(List.of("09:00", "14:00", "10:00", "09:00"),
                all.stream().map(Timetable::getStartTime).toList());

        List<Timetable> byStudent = timetableRepository.findByStudentSectionOrderByDayAndTime("A", 4, "CSE");
        assertEquals(4, byStudent.size());
        assertEquals("MONDAY", byStudent.get(0).getDayOfWeek());
        assertEquals("FRIDAY", byStudent.get(3).getDayOfWeek());
        assertTrue(Hibernate.isInitialized(byStudent.get(0).getCourse()));
        assertTrue(Hibernate.isInitialized(byStudent.get(0).getCourse().getInstructor()));
        assertTrue(Hibernate.isInitialized(byStudent.get(0).getSection()));

        List<Timetable> byInstructor = timetableRepository.findByInstructorIdOrderByDayAndTime(instructor.getId());
        assertEquals(List.of("MONDAY", "MONDAY", "WEDNESDAY", "FRIDAY"),
                byInstructor.stream().map(Timetable::getDayOfWeek).toList());
    }

    @Test
    void announcementAndEventQueries_filterByRoleAndTop5Upcoming() {
        User admin = persistUser("Admin", "admin@lms.edu", Role.ADMIN);

        announcementRepository.save(Announcement.builder()
                .title("For All").content("A").priority("LOW").targetRole("ALL").createdBy(admin).build());
        announcementRepository.save(Announcement.builder()
                .title("For Students").content("B").priority("HIGH").targetRole("STUDENT").createdBy(admin).build());
        announcementRepository.save(Announcement.builder()
                .title("For Instructors").content("C").priority("MEDIUM").targetRole("INSTRUCTOR").createdBy(admin).build());

        LocalDateTime now = LocalDateTime.now();
        eventRepository.save(Event.builder()
                .title("Past Event").eventDate(now.minusDays(2)).createdBy(admin).build());
        for (int i = 6; i >= 1; i--) {
            eventRepository.save(Event.builder()
                    .title("Future " + i)
                    .eventDate(now.plusDays(i))
                    .createdBy(admin)
                    .build());
        }

        entityManager.flush();
        entityManager.clear();

        List<Announcement> studentAnnouncements =
                announcementRepository.findByTargetRoleOrTargetRoleOrderByCreatedAtDesc("STUDENT", "ALL");
        assertEquals(2, studentAnnouncements.size());
        assertTrue(studentAnnouncements.stream().noneMatch(a -> "INSTRUCTOR".equals(a.getTargetRole())));
        studentAnnouncements.forEach(a -> {
            assertTrue(Hibernate.isInitialized(a.getCreatedBy()));
            assertEquals("Admin", a.getCreatedBy().getName());
        });

        List<Event> top5Upcoming = eventRepository.findTop5ByEventDateAfterOrderByEventDateAsc(now);
        assertEquals(5, top5Upcoming.size());
        assertEquals(List.of("Future 1", "Future 2", "Future 3", "Future 4", "Future 5"),
                top5Upcoming.stream().map(Event::getTitle).toList());
        top5Upcoming.forEach(e -> assertTrue(Hibernate.isInitialized(e.getCreatedBy())));
    }
}
