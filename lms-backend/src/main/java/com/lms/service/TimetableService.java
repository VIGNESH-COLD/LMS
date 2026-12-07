package com.lms.service;

import com.lms.model.*;
import com.lms.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
@RequiredArgsConstructor
@SuppressWarnings("null")
public class TimetableService {

    private final TimetableRepository timetableRepository;
    private final CourseRepository courseRepository;
    private final SectionRepository sectionRepository;
    private final UserRepository userRepository;

    public List<Timetable> getAll() {
        return timetableRepository.findAllByOrderByDayOfWeekAscStartTimeAsc();
    }

    public List<Timetable> getByCourse(Long courseId) {
        return timetableRepository.findByCourseId(courseId);
    }

    public List<Timetable> getBySection(Long sectionId) {
        return timetableRepository.findBySectionIdOrderByDayOfWeekAscStartTimeAsc(sectionId);
    }

    public List<Timetable> getMyTimetable(String email) {
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) return new ArrayList<>();

        if (user.getRole() == Role.INSTRUCTOR) {
            return timetableRepository.findByInstructorIdOrderByDayAndTime(user.getId());
        } else if (user.getRole() == Role.STUDENT) {
            if (user.getSection() == null || user.getSemester() == null || user.getDepartment() == null) {
                return new ArrayList<>();
            }
            return timetableRepository.findByStudentSectionOrderByDayAndTime(
                    user.getSection(), user.getSemester(), user.getDepartment());
        }
        return new ArrayList<>();
    }

    public List<Timetable> getByDay(String dayOfWeek) {
        return timetableRepository.findByDayOfWeekOrderByStartTimeAsc(dayOfWeek);
    }

    public Timetable create(Long courseId, String dayOfWeek, String startTime, String endTime, String room, String building, Long sectionId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("Course not found"));
        Timetable timetable = Timetable.builder()
                .course(course)
                .dayOfWeek(dayOfWeek)
                .startTime(startTime)
                .endTime(endTime)
                .room(room)
                .building(building)
                .build();
                
        if (sectionId != null) {
            Section section = sectionRepository.findById(sectionId)
                    .orElseThrow(() -> new IllegalArgumentException("Section not found"));
            timetable.setSection(section);
        }
                
        return timetableRepository.save(timetable);
    }

    public void delete(Long id) {
        timetableRepository.deleteById(id);
    }
}
