package com.lms.service;

import com.lms.dto.*;
import com.lms.model.*;
import com.lms.model.Module;
import com.lms.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@SuppressWarnings("null")
public class CourseService {

    private final CourseRepository courseRepository;
    private final ModuleRepository moduleRepository;
    private final MaterialRepository materialRepository;
    private final UserRepository userRepository;
    private final EnrollmentRepository enrollmentRepository;

    public CourseResponse createCourse(CourseRequest request, Long instructorId) {
        User instructor = userRepository.findById(instructorId)
                .orElseThrow(() -> new RuntimeException("Instructor not found"));

        Course course = Course.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .thumbnail(request.getThumbnail())
                .instructor(instructor)
                .build();

        course = courseRepository.save(course);
        return toCourseResponse(course, 0, 0, null);
    }

    public List<CourseResponse> getAllCourses() {
        return toCourseResponses(courseRepository.findAll());
    }

    public CourseResponse getCourseById(Long id) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Course not found"));
        List<Module> modules = moduleRepository.findByCourseIdOrderByOrderIndexAsc(id);
        List<ModuleResponse> moduleResponses = toModuleResponses(modules);
        int studentCount = (int) enrollmentRepository.countByCourseId(id);
        return toCourseResponse(course, moduleResponses.size(), studentCount, moduleResponses);
    }

    public List<CourseResponse> getCoursesByInstructor(Long instructorId) {
        return toCourseResponses(courseRepository.findByInstructorId(instructorId));
    }

    public List<CourseResponse> getEnrolledCourses(Long studentId) {
        List<Course> courses = enrollmentRepository.findByStudentIdWithCourse(studentId).stream()
                .map(Enrollment::getCourse)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        return toCourseResponses(courses);
    }

    public CourseResponse updateCourse(Long id, CourseRequest request, Long instructorId) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Course not found"));

        if (!course.getInstructor().getId().equals(instructorId)) {
            throw new RuntimeException("Unauthorized to update this course");
        }

        course.setTitle(request.getTitle());
        course.setDescription(request.getDescription());
        if (request.getThumbnail() != null) course.setThumbnail(request.getThumbnail());

        course = courseRepository.save(course);
        return toCourseResponses(List.of(course)).getFirst();
    }

    public void deleteCourse(Long id, Long instructorId) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Course not found"));
        if (!course.getInstructor().getId().equals(instructorId)) {
            throw new RuntimeException("Unauthorized to delete this course");
        }
        courseRepository.delete(course);
    }

    // Module CRUD
    public ModuleResponse addModule(Long courseId, ModuleRequest request, Long instructorId) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new RuntimeException("Course not found"));
        if (!course.getInstructor().getId().equals(instructorId)) {
            throw new RuntimeException("Unauthorized");
        }

        Module module = Module.builder()
                .title(request.getTitle())
                .description(request.getDescription())
                .orderIndex(request.getOrderIndex())
                .course(course)
                .build();

        module = moduleRepository.save(module);
        return toModuleResponse(module, List.of());
    }

    public List<ModuleResponse> getModulesByCourse(Long courseId) {
        return toModuleResponses(moduleRepository.findByCourseIdOrderByOrderIndexAsc(courseId));
    }

    public void deleteModule(Long moduleId, Long instructorId) {
        Module module = moduleRepository.findById(moduleId)
                .orElseThrow(() -> new RuntimeException("Module not found"));
        if (!module.getCourse().getInstructor().getId().equals(instructorId)) {
            throw new RuntimeException("Unauthorized");
        }
        moduleRepository.delete(module);
    }

    // Material management
    public MaterialResponse addMaterial(Long moduleId, String title, MaterialType type,
                                         String url, String fileName, Long fileSize, Long instructorId) {
        Module module = moduleRepository.findById(moduleId)
                .orElseThrow(() -> new RuntimeException("Module not found"));
        if (!module.getCourse().getInstructor().getId().equals(instructorId)) {
            throw new RuntimeException("Unauthorized");
        }

        Material material = Material.builder()
                .title(title)
                .type(type)
                .url(url)
                .fileName(fileName)
                .fileSize(fileSize)
                .module(module)
                .build();

        material = materialRepository.save(material);
        return toMaterialResponse(material);
    }

    // Search
    public List<CourseResponse> searchCourses(String keyword) {
        return toCourseResponses(courseRepository.findByTitleContainingIgnoreCase(keyword));
    }

    // Mappers
    private List<CourseResponse> toCourseResponses(List<Course> courses) {
        if (courses == null || courses.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> courseIds = courses.stream().map(Course::getId).collect(Collectors.toList());

        Map<Long, Integer> moduleCounts = CourseCount.toIntMap(moduleRepository.countByCourseIds(courseIds));
        Map<Long, Integer> studentCounts = CourseCount.toIntMap(enrollmentRepository.countByCourseIds(courseIds));

        return courses.stream()
                .map(course -> toCourseResponse(
                        course,
                        moduleCounts.getOrDefault(course.getId(), 0),
                        studentCounts.getOrDefault(course.getId(), 0),
                        null))
                .collect(Collectors.toList());
    }

    private CourseResponse toCourseResponse(Course course, int moduleCount, int studentCount, List<ModuleResponse> modules) {
        return CourseResponse.builder()
                .id(course.getId())
                .title(course.getTitle())
                .description(course.getDescription())
                .thumbnail(course.getThumbnail())
                .instructorName(course.getInstructor().getName())
                .instructorId(course.getInstructor().getId())
                .createdAt(course.getCreatedAt())
                .moduleCount(moduleCount)
                .studentCount(studentCount)
                .modules(modules)
                .build();
    }

    private List<ModuleResponse> toModuleResponses(List<Module> modules) {
        if (modules == null || modules.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> moduleIds = modules.stream()
                .map(Module::getId)
                .filter(Objects::nonNull)
                .toList();
        Map<Long, List<Material>> materialsByModule = moduleIds.isEmpty()
                ? Map.of()
                : materialRepository.findByModuleIdInOrderByIdAsc(moduleIds).stream()
                        .collect(Collectors.groupingBy(m -> m.getModule().getId()));
        return modules.stream()
                .map(module -> toModuleResponse(module, materialsByModule.getOrDefault(module.getId(), List.of())))
                .collect(Collectors.toList());
    }

    private ModuleResponse toModuleResponse(Module module, List<Material> materials) {
        return ModuleResponse.builder()
                .id(module.getId())
                .title(module.getTitle())
                .description(module.getDescription())
                .orderIndex(module.getOrderIndex())
                .materials(materials.stream()
                        .map(this::toMaterialResponse)
                        .collect(Collectors.toList()))
                .build();
    }

    private MaterialResponse toMaterialResponse(Material material) {
        return MaterialResponse.builder()
                .id(material.getId())
                .title(material.getTitle())
                .type(material.getType().name())
                .url(material.getUrl())
                .fileName(material.getFileName())
                .fileSize(material.getFileSize())
                .build();
    }
}
