package com.lms.service;

import com.lms.model.*;
import com.lms.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TimetableServiceTest {

    @Mock private TimetableRepository timetableRepository;
    @Mock private CourseRepository courseRepository;
    @Mock private SectionRepository sectionRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks private TimetableService timetableService;

    @Test
    void getMyTimetable_instructor_queriesByInstructorId() {
        User instructor = User.builder().id(5L).email("prof@lms.edu").role(Role.INSTRUCTOR).build();
        Timetable t = Timetable.builder().id(1L).dayOfWeek("MONDAY").startTime("09:00").build();

        when(userRepository.findByEmail("prof@lms.edu")).thenReturn(Optional.of(instructor));
        when(timetableRepository.findByInstructorIdOrderByDayAndTime(5L)).thenReturn(List.of(t));

        List<Timetable> result = timetableService.getMyTimetable("prof@lms.edu");

        assertEquals(1, result.size());
        verify(timetableRepository, never()).findAll();
    }

    @Test
    void getMyTimetable_studentWithMissingSection_returnsEmptyWithoutQueryingTimetables() {
        User student = User.builder().id(6L).email("stu@lms.edu").role(Role.STUDENT).department("CSE").semester(null).section("A").build();
        when(userRepository.findByEmail("stu@lms.edu")).thenReturn(Optional.of(student));

        List<Timetable> result = timetableService.getMyTimetable("stu@lms.edu");

        assertTrue(result.isEmpty());
        verifyNoInteractions(timetableRepository);
    }

    @Test
    void getMyTimetable_studentWithCompleteInfo_queriesBySectionSemesterDepartment() {
        User student = User.builder().id(7L).email("stu2@lms.edu").role(Role.STUDENT).department("CSE").semester(4).section("A").build();
        Timetable t = Timetable.builder().id(2L).dayOfWeek("TUESDAY").startTime("10:00").build();

        when(userRepository.findByEmail("stu2@lms.edu")).thenReturn(Optional.of(student));
        when(timetableRepository.findByStudentSectionOrderByDayAndTime("A", 4, "CSE")).thenReturn(List.of(t));

        List<Timetable> result = timetableService.getMyTimetable("stu2@lms.edu");

        assertEquals(1, result.size());
        verify(timetableRepository, never()).findAll();
    }

    @Test
    void create_missingSection_throwsIllegalArgumentException() {
        Course course = Course.builder().id(1L).title("OS").build();
        when(courseRepository.findById(1L)).thenReturn(Optional.of(course));
        when(sectionRepository.findById(999L)).thenReturn(Optional.empty());

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> timetableService.create(1L, "MONDAY", "09:00", "10:00", "101", "Main", 999L));

        assertEquals("Section not found", ex.getMessage());
        verify(timetableRepository, never()).save(any());
    }
}
