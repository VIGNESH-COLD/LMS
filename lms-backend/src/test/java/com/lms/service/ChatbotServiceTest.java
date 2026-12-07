package com.lms.service;

import com.lms.model.*;
import com.lms.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatbotServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private CourseRepository courseRepository;
    @Mock private EnrollmentRepository enrollmentRepository;
    @Mock private InternalMarkRepository internalMarkRepository;
    @Mock private TimetableRepository timetableRepository;
    @Mock private EventRepository eventRepository;
    @Mock private AnnouncementRepository announcementRepository;
    @Mock private AchievementRepository achievementRepository;
    @Mock private DepartmentRepository departmentRepository;
    @Mock private QuizRepository quizRepository;
    @Mock private AssignmentRepository assignmentRepository;
    @Mock private GroqChatClient groqChatClient;

    @InjectMocks
    private ChatbotService chatbotService;

    @Test
    void chat_studentRole_filtersAnnouncementsByRoleAndSkipsTimetableWhenSectionNull() {
        User student = User.builder()
                .id(7L)
                .name("Alice")
                .email("alice@lms.edu")
                .role(Role.STUDENT)
                .department("CSE")
                .semester(4)
                .section(null)
                .build();

        Announcement studentNotice = Announcement.builder()
                .id(1L).title("Student Notice").content("Exam room updated").targetRole("STUDENT").build();
        Announcement allNotice = Announcement.builder()
                .id(2L).title("Campus Notice").content("Holiday Friday").targetRole("ALL").build();

        when(userRepository.findByEmail("alice@lms.edu")).thenReturn(Optional.of(student));
        when(groqChatClient.isConfigured()).thenReturn(true);
        when(enrollmentRepository.findByStudentIdWithCourse(7L)).thenReturn(List.of());
        when(internalMarkRepository.findByStudentId(7L)).thenReturn(List.of());
        when(achievementRepository.findByStudentIdOrderByAwardedAtDesc(7L)).thenReturn(List.of());
        when(eventRepository.findTop5ByEventDateAfterOrderByEventDateAsc(any(LocalDateTime.class)))
                .thenReturn(List.of());
        when(announcementRepository.findByTargetRoleOrTargetRoleOrderByCreatedAtDesc("STUDENT", "ALL"))
                .thenReturn(List.of(studentNotice, allNotice));
        when(groqChatClient.chat(anyString(), eq("Any announcements?"), isNull()))
                .thenReturn("Here are your announcements.");

        String reply = chatbotService.chat("alice@lms.edu", "Any announcements?", null);

        assertEquals("Here are your announcements.", reply);
        verifyNoInteractions(timetableRepository);
        verify(announcementRepository).findByTargetRoleOrTargetRoleOrderByCreatedAtDesc("STUDENT", "ALL");
        verify(announcementRepository, never()).findAllByOrderByCreatedAtDesc();

        ArgumentCaptor<String> promptCaptor = ArgumentCaptor.forClass(String.class);
        verify(groqChatClient).chat(promptCaptor.capture(), eq("Any announcements?"), isNull());
        String prompt = promptCaptor.getValue();
        assertTrue(prompt.contains("Student Notice"));
        assertTrue(prompt.contains("Campus Notice"));
        assertTrue(prompt.contains("No timetable available."));
    }

    @Test
    void chat_instructorRole_usesCourseCountProjectionAndInstructorTimetable() {
        User instructor = User.builder()
                .id(15L)
                .name("Dr. Knuth")
                .email("knuth@lms.edu")
                .role(Role.INSTRUCTOR)
                .department("CSE")
                .build();
        Course algorithms = Course.builder().id(101L).title("Algorithms").instructor(instructor).build();
        Timetable slot = Timetable.builder()
                .id(1L).course(algorithms).dayOfWeek("MONDAY").startTime("09:00").endTime("10:00").room("C-201").build();

        when(userRepository.findByEmail("knuth@lms.edu")).thenReturn(Optional.of(instructor));
        when(groqChatClient.isConfigured()).thenReturn(true);
        when(courseRepository.findByInstructorId(15L)).thenReturn(List.of(algorithms));
        when(enrollmentRepository.countByCourseIds(List.of(101L)))
                .thenReturn(List.of(courseCount(101L, 38L)));
        when(quizRepository.findByCourseIdIn(List.of(101L))).thenReturn(List.of());
        when(assignmentRepository.findByCourseIdIn(List.of(101L))).thenReturn(List.of());
        when(timetableRepository.findByInstructorIdOrderByDayAndTime(15L)).thenReturn(List.of(slot));
        when(eventRepository.findTop5ByEventDateAfterOrderByEventDateAsc(any(LocalDateTime.class)))
                .thenReturn(List.of());
        when(announcementRepository.findByTargetRoleOrTargetRoleOrderByCreatedAtDesc("INSTRUCTOR", "ALL"))
                .thenReturn(List.of());
        when(groqChatClient.chat(anyString(), eq("Show my courses"), isNull()))
                .thenReturn("Algorithms has 38 students.");

        String reply = chatbotService.chat("knuth@lms.edu", "Show my courses", null);

        assertEquals("Algorithms has 38 students.", reply);
        verify(enrollmentRepository).countByCourseIds(List.of(101L));
        verify(enrollmentRepository, never()).countByCourseId(anyLong());

        ArgumentCaptor<String> promptCaptor = ArgumentCaptor.forClass(String.class);
        verify(groqChatClient).chat(promptCaptor.capture(), eq("Show my courses"), isNull());
        String prompt = promptCaptor.getValue();
        assertTrue(prompt.contains("Algorithms (38 students enrolled)"));
        assertTrue(prompt.contains("09:00-10:00"));
    }

    @Test
    void chat_adminRole_usesAllAnnouncementsAndBoundsUserLists() {
        User admin = User.builder()
                .id(1L)
                .name("Admin")
                .email("admin@lms.edu")
                .role(Role.ADMIN)
                .build();

        List<User> manyStudents = new ArrayList<>();
        for (int i = 1; i <= 30; i++) {
            manyStudents.add(User.builder().id((long) i).name("Stu " + i).email("s" + i + "@lms.edu").role(Role.STUDENT).build());
        }
        List<User> manyFaculty = new ArrayList<>();
        for (int i = 1; i <= 27; i++) {
            manyFaculty.add(User.builder().id(100L + i).name("Fac " + i).email("f" + i + "@lms.edu").role(Role.INSTRUCTOR).build());
        }

        when(userRepository.findByEmail("admin@lms.edu")).thenReturn(Optional.of(admin));
        when(groqChatClient.isConfigured()).thenReturn(true);
        when(userRepository.findByRole(Role.STUDENT)).thenReturn(manyStudents);
        when(userRepository.findByRole(Role.INSTRUCTOR)).thenReturn(manyFaculty);
        when(courseRepository.count()).thenReturn(4L);
        when(departmentRepository.findAll()).thenReturn(List.of(Department.builder().id(1L).name("CSE").build()));
        when(courseRepository.findAll()).thenReturn(List.of());
        when(eventRepository.findTop5ByEventDateAfterOrderByEventDateAsc(any(LocalDateTime.class)))
                .thenReturn(List.of());
        when(announcementRepository.findAllByOrderByCreatedAtDesc())
                .thenReturn(List.of(Announcement.builder().id(9L).title("All Staff").content("Audit").build()));
        when(groqChatClient.chat(anyString(), eq("Stats?"), isNull()))
                .thenReturn("30 students.");

        String reply = chatbotService.chat("admin@lms.edu", "Stats?", null);

        assertEquals("30 students.", reply);
        verify(announcementRepository).findAllByOrderByCreatedAtDesc();
        verify(announcementRepository, never()).findByTargetRoleOrTargetRoleOrderByCreatedAtDesc(anyString(), anyString());

        ArgumentCaptor<String> promptCaptor = ArgumentCaptor.forClass(String.class);
        verify(groqChatClient).chat(promptCaptor.capture(), eq("Stats?"), isNull());
        String prompt = promptCaptor.getValue();
        assertTrue(prompt.contains("Total Students: 30"));
        assertTrue(prompt.contains("Total Faculty: 27"));
        assertTrue(prompt.contains("... and 5 more"));
        assertTrue(prompt.contains("... and 2 more"));
        assertFalse(prompt.contains("Stu 26"));
        assertFalse(prompt.contains("Fac 26"));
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
