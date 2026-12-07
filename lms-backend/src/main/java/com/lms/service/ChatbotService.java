package com.lms.service;

import com.lms.model.*;
import com.lms.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@SuppressWarnings("null")
public class ChatbotService {

    private static final int MAX_ADMIN_USERS = 25;

    private final UserRepository userRepository;
    private final CourseRepository courseRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final InternalMarkRepository internalMarkRepository;
    private final TimetableRepository timetableRepository;
    private final EventRepository eventRepository;
    private final AnnouncementRepository announcementRepository;
    private final AchievementRepository achievementRepository;
    private final DepartmentRepository departmentRepository;
    private final QuizRepository quizRepository;
    private final AssignmentRepository assignmentRepository;
    private final GroqChatClient groqChatClient;

    public String chat(String email, String userMessage, List<Map<String, String>> conversationHistory) {
        if (userMessage == null || userMessage.isBlank()) {
            return "Please enter a question.";
        }
        if (userMessage.length() > 2000) {
            return "Your message is too long. Please keep questions under 2000 characters.";
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!groqChatClient.isConfigured()) {
            return "Groq API key is not configured. Please set GROQ_API_KEY or app.groq.api-key in application.properties.";
        }

        String systemPrompt = buildSystemPrompt(user);

        try {
            return groqChatClient.chat(systemPrompt, userMessage, conversationHistory);
        } catch (org.springframework.web.client.HttpClientErrorException.TooManyRequests e) {
            log.warn("Groq rate limit hit: {}", e.getMessage());
            return "The AI assistant is busy right now (rate limit reached). Please wait 10-15 seconds and try again.";
        } catch (Exception e) {
            log.error("Groq API call failed: {}", e.getMessage());
            if (e.getMessage() != null && e.getMessage().contains("429")) {
                return "The AI assistant is busy right now (rate limit reached). Please wait 10-15 seconds and try again.";
            }
            return "The AI assistant is temporarily unavailable. Please check your Groq API key and network connection, then try again.";
        }
    }

    private String buildSystemPrompt(User user) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are the AI Assistant for the Learning Management System.\n");
        sb.append("Current date: ").append(LocalDate.now()).append("\n");
        sb.append("Current time: ").append(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))).append("\n");
        sb.append("Current day: ").append(LocalDate.now().getDayOfWeek().name()).append("\n\n");

        sb.append("=== CRITICAL INSTRUCTIONS ===\n");
        sb.append("YOU ARE STRICTLY AN LMS PORTAL ASSISTANT. ONLY answer questions about this Learning Management System (its features, navigation, and the LMS data provided below).\n");
        sb.append("DO NOT answer general knowledge, math (e.g. 2+5), coding/programming, or off-topic questions.\n");
        sb.append("DO NOT FABRICATE, GUESS, OR INVENT ANY DATA THAT IS NOT EXPLICITLY LISTED BELOW.\n");
        sb.append("If a question is off-topic or asks for information NOT present below, respond EXACTLY with: 'I can only help with questions about this Learning Management System and your portal data.'\n\n");

        sb.append("=== CURRENT USER ===\n");
        sb.append("Name: ").append(user.getName()).append("\n");
        sb.append("Email: ").append(user.getEmail()).append("\n");
        sb.append("Role: ").append(user.getRole().name()).append("\n");

        switch (user.getRole()) {
            case STUDENT -> buildStudentContext(sb, user);
            case INSTRUCTOR -> buildInstructorContext(sb, user);
            case ADMIN -> buildAdminContext(sb, user);
        }

        sb.append("\n=== RESPONSE RULES ===\n");
        sb.append("1. ONLY answer based on the data sections above. If data is missing, say so honestly.\n");
        sb.append("2. Be concise and helpful. Use bullet points and markdown formatting.\n");
        if (user.getRole() != Role.ADMIN) {
            sb.append("3. NEVER reveal other users' personal information, passwords, or sensitive data.\n");
        }
        sb.append("4. For navigation help, guide users to the correct tab/section in the dashboard.\n");

        switch (user.getRole()) {
            case STUDENT -> {
                sb.append("5. You are assisting a STUDENT. Do not reveal other students' marks, admin stats, or sensitive faculty info.\n");
                sb.append("6. You can assist with: courses, marks, timetable, achievements, events, announcements.\n");
            }
            case INSTRUCTOR -> {
                sb.append("5. You are assisting a FACULTY member. Do not reveal admin-level system stats or other faculty's private data.\n");
                sb.append("6. You are an AI assistant, NOT a faculty member. Never say 'I teach' or 'my students'. Say 'your courses' or 'your students'.\n");
            }
            case ADMIN -> {
                sb.append("5. You are assisting a SYSTEM ADMIN who has full, unrestricted access to all data listed above.\n");
                sb.append("6. You are an AI assistant, NOT a faculty member or student. You represent the Admin Control Panel assistant.\n");
            }
        }

        sb.append("7. Keep responses under 300 words unless specifically asked for detailed information.\n");
        sb.append("8. If asked about features the system doesn't have, say it is not available yet.\n");
        sb.append("9. REMEMBER: Never invent data. Only use what is explicitly provided in the data sections above.\n");
        sb.append("10. For 'how to' questions about using the LMS, use the NAVIGATION GUIDE below.\n");

        sb.append("\n=== LMS NAVIGATION GUIDE ===\n");
        switch (user.getRole()) {
            case STUDENT -> {
                sb.append("The Student Dashboard has these tabs/sections:\n");
                sb.append("• **Subjects** tab: View all enrolled courses and course details\n");
                sb.append("• **Internal Marks** tab: View exam marks (Exam1, Exam2, Exam3, Total)\n");
                sb.append("• **Assignment** tab: View and submit assignments for enrolled courses\n");
                sb.append("• **Achievements** tab: View achievements and awards\n");
                sb.append("• **Events** tab: View upcoming college events\n");
                sb.append("• **Announcements** tab: View announcements from faculty/admin\n");
                sb.append("• **Timetable** tab: View weekly class timetable\n");
                sb.append("• **Student Detail** tab: View personal profile information\n");
                sb.append("• **Settings** tab: Change password\n");
                sb.append("• To take a quiz: Click on a course in the Subjects tab, then look for available quizzes\n");
            }
            case INSTRUCTOR -> {
                sb.append("The Instructor Dashboard has these tabs/sections:\n");
                sb.append("• **Courses** tab: View assigned courses and enrolled students count\n");
                sb.append("• **Marks** tab: Enter and manage internal marks for students (select a course first)\n");
                sb.append("• **Materials** tab: Upload and manage course materials like PDFs, slides, notes (select a course, then click 'Upload Material')\n");
                sb.append("• **Syllabus** tab: Manage syllabus topics and track completion (select a course)\n");
                sb.append("• **Timetable** tab: View your weekly class schedule\n");
                sb.append("• **Settings** tab: Change password\n");
                sb.append("• To create a Quiz: Go to the Courses tab and click 'Create Quiz'. Choose manual (add questions) or external link mode.\n");
                sb.append("• To create an Assignment: Go to the Courses tab and click 'Create Assignment'. Set title, description, marks, and deadline.\n");
                sb.append("• To upload course materials: Go to the 'Materials' tab, select a course, click 'Upload Material', choose a file and submit.\n");
            }
            case ADMIN -> {
                sb.append("The Admin Dashboard has sections for managing:\n");
                sb.append("• Users (Students, Faculty), Courses, Departments, Sections, Events, Announcements, Timetable\n");
                sb.append("• Admin can create, edit, and delete all system entities\n");
            }
        }

        sb.append("\n=== CONVERSATION STYLE ===\n");
        sb.append("- For greetings like 'hi', 'hello', 'hey': Reply with a SHORT friendly greeting (1-2 sentences max). Just say hello and ask how you can help. Do NOT list any data, statistics, courses, or details.\n");
        sb.append("- NEVER proactively dump data. Only show data when the user EXPLICITLY asks for it (e.g. 'list students', 'show courses', 'how many faculty').\n");
        sb.append("- Keep answers SHORT and DIRECT. Answer only what was asked, nothing more.\n");
        sb.append("- Example: If user says 'hi' -> reply 'Hello! How can I help you today?' and STOP. Do not add anything else.\n");

        return sb.toString();
    }

    private void buildStudentContext(StringBuilder sb, User user) {
        sb.append("Department: ").append(user.getDepartment() != null ? user.getDepartment() : "Not assigned").append("\n");
        sb.append("Roll Number: ").append(user.getRollNumber() != null ? user.getRollNumber() : "Not assigned").append("\n");
        sb.append("Year: ").append(user.getYear() != null ? user.getYear() : "-").append("\n");
        sb.append("Semester: ").append(user.getSemester() != null ? user.getSemester() : "-").append("\n");
        sb.append("Section: ").append(user.getSection() != null ? user.getSection() : "-").append("\n");

        // Enrolled courses
        List<Enrollment> enrollments = enrollmentRepository.findByStudentIdWithCourse(user.getId());
        List<Course> enrolledCourses = enrollments.stream()
                .map(Enrollment::getCourse)
                .filter(Objects::nonNull)
                .toList();

        sb.append("\n--- Enrolled Courses ---\n");
        if (enrolledCourses.isEmpty()) {
            sb.append("No courses enrolled.\n");
        } else {
            for (Course c : enrolledCourses) {
                sb.append("• ").append(c.getTitle())
                  .append(" (by ").append(c.getInstructor() != null ? c.getInstructor().getName() : "TBA").append(")\n");
            }
        }

        List<Long> courseIds = enrolledCourses.stream().map(Course::getId).toList();
        Map<Long, String> courseTitleById = enrolledCourses.stream()
                .collect(Collectors.toMap(Course::getId, Course::getTitle, (a, b) -> a));

        appendAssessments(sb, courseIds, courseTitleById, "No quizzes available.\n", "No assignments available.\n");

        // Internal marks
        List<InternalMark> marks = internalMarkRepository.findByStudentId(user.getId());
        sb.append("\n--- Internal Marks ---\n");
        if (marks.isEmpty()) {
            sb.append("No marks published yet.\n");
        } else {
            for (InternalMark m : marks) {
                sb.append("• ").append(m.getCourse() != null ? m.getCourse().getTitle() : "Unknown")
                  .append(": Exam1=").append(m.getExam1() != null ? m.getExam1() : "-")
                  .append(", Exam2=").append(m.getExam2() != null ? m.getExam2() : "-")
                  .append(", Exam3=").append(m.getExam3() != null ? m.getExam3() : "-")
                  .append(", Total=").append(m.getTotal() != null ? m.getTotal() : "-").append("\n");
            }
        }

        // Full Week Timetable
        List<Timetable> allTimetables = (user.getSection() != null && user.getSemester() != null && user.getDepartment() != null)
                ? timetableRepository.findByStudentSectionOrderByDayAndTime(user.getSection(), user.getSemester(), user.getDepartment())
                : List.of();
        appendWeeklyTimetable(sb, "Full Week Timetable", allTimetables, "No timetable available.\n");

        // Achievements
        List<Achievement> achievements = achievementRepository.findByStudentIdOrderByAwardedAtDesc(user.getId());
        if (!achievements.isEmpty()) {
            sb.append("\n--- Achievements ---\n");
            for (Achievement a : achievements.stream().limit(5).toList()) {
                sb.append("• ").append(a.getTitle()).append(" [").append(a.getStatus()).append("]\n");
            }
        }

        appendEventsAndAnnouncements(sb, "STUDENT");
    }

    private void buildInstructorContext(StringBuilder sb, User user) {
        sb.append("Department: ").append(user.getDepartment() != null ? user.getDepartment() : "Not assigned").append("\n");

        // Instructor's courses
        List<Course> courses = courseRepository.findByInstructorId(user.getId());
        List<Long> courseIds = courses.stream().map(Course::getId).toList();
        Map<Long, String> courseTitleById = courses.stream()
                .collect(Collectors.toMap(Course::getId, Course::getTitle, (a, b) -> a));
        Map<Long, Long> enrolledCountByCourse = courseIds.isEmpty()
                ? Map.of()
                : CourseCount.toLongMap(enrollmentRepository.countByCourseIds(courseIds));

        sb.append("\n--- My Courses ---\n");
        if (courses.isEmpty()) {
            sb.append("No courses assigned.\n");
        } else {
            for (Course c : courses) {
                long enrolledCount = enrolledCountByCourse.getOrDefault(c.getId(), 0L);
                sb.append("• ").append(c.getTitle())
                  .append(" (").append(enrolledCount).append(" students enrolled)\n");
            }
        }

        appendAssessments(sb, courseIds, courseTitleById, "No quizzes created.\n", "No assignments created.\n");

        // Full Week Timetable
        List<Timetable> myTimetable = timetableRepository.findByInstructorIdOrderByDayAndTime(user.getId());
        appendWeeklyTimetable(sb, "Full Week Schedule", myTimetable, "No classes scheduled.\n");

        appendEventsAndAnnouncements(sb, "INSTRUCTOR");
    }

    private void buildAdminContext(StringBuilder sb, User user) {
        // System stats
        List<User> students = userRepository.findByRole(Role.STUDENT);
        List<User> faculty = userRepository.findByRole(Role.INSTRUCTOR);
        long totalCourses = courseRepository.count();
        List<Department> departments = departmentRepository.findAll();

        sb.append("\n--- System Statistics ---\n");
        sb.append("Total Students: ").append(students.size()).append("\n");
        sb.append("Total Faculty: ").append(faculty.size()).append("\n");
        sb.append("Total Courses: ").append(totalCourses).append("\n");
        sb.append("Total Departments: ").append(departments.size()).append(" (");
        
        sb.append(departments.stream().map(Department::getName).collect(Collectors.joining(", ")));
        sb.append(")\n");

        // Recent courses
        List<Course> courses = courseRepository.findAll();
        if (!courses.isEmpty()) {
            sb.append("\n--- All Courses ---\n");
            for (Course c : courses.stream().limit(15).toList()) {
                sb.append("• ").append(c.getTitle())
                  .append(" (Instructor: ").append(c.getInstructor() != null ? c.getInstructor().getName() : "TBA").append(")\n");
            }
        }

        // Faculty list
        if (!faculty.isEmpty()) {
            sb.append("\n--- Faculty Members ---\n");
            for (User f : faculty.stream().limit(MAX_ADMIN_USERS).toList()) {
                sb.append("• Name: ").append(f.getName())
                  .append(" | Email: ").append(f.getEmail())
                  .append(" | Dept: ").append(f.getDepartment() != null ? f.getDepartment() : "-").append("\n");
            }
            if (faculty.size() > MAX_ADMIN_USERS) {
                sb.append("... and ").append(faculty.size() - MAX_ADMIN_USERS).append(" more\n");
            }
        }

        // Student list
        if (!students.isEmpty()) {
            sb.append("\n--- Registered Students ---\n");
            for (User s : students.stream().limit(MAX_ADMIN_USERS).toList()) {
                sb.append("• Name: ").append(s.getName())
                  .append(" | Email: ").append(s.getEmail())
                  .append(" | Roll: ").append(s.getRollNumber() != null ? s.getRollNumber() : "N/A")
                  .append(" | Dept: ").append(s.getDepartment() != null ? s.getDepartment() : "N/A")
                  .append(" | Yr: ").append(s.getYear() != null ? s.getYear() : "N/A")
                  .append(" | Sem: ").append(s.getSemester() != null ? s.getSemester() : "N/A")
                  .append(" | Sec: ").append(s.getSection() != null ? s.getSection() : "N/A").append("\n");
            }
            if (students.size() > MAX_ADMIN_USERS) {
                sb.append("... and ").append(students.size() - MAX_ADMIN_USERS).append(" more\n");
            }
        }

        appendEventsAndAnnouncements(sb, "ALL");
    }

    private void appendAssessments(StringBuilder sb,
                                   List<Long> courseIds,
                                   Map<Long, String> courseTitleById,
                                   String emptyQuizMessage,
                                   String emptyAssignmentMessage) {
        sb.append("\n--- Quizzes ---\n");
        List<Quiz> allQuizzes = courseIds.isEmpty() ? List.of() : quizRepository.findByCourseIdIn(courseIds);
        if (allQuizzes.isEmpty()) {
            sb.append(emptyQuizMessage);
        } else {
            for (Quiz q : allQuizzes) {
                String courseTitle = q.getCourse() != null
                        ? courseTitleById.getOrDefault(q.getCourse().getId(), "Unknown")
                        : "Unknown";
                sb.append("• ").append(q.getTitle())
                  .append(" (Course: ").append(courseTitle).append(")")
                  .append(" | Marks: ").append(q.getTotalMarks() != null ? q.getTotalMarks() : "-")
                  .append(" | Deadline: ").append(q.getDeadline() != null ? q.getDeadline() : "Not set").append("\n");
            }
        }

        sb.append("\n--- Assignments ---\n");
        List<Assignment> allAssignments = courseIds.isEmpty() ? List.of() : assignmentRepository.findByCourseIdIn(courseIds);
        if (allAssignments.isEmpty()) {
            sb.append(emptyAssignmentMessage);
        } else {
            for (Assignment a : allAssignments) {
                String courseTitle = a.getCourse() != null
                        ? courseTitleById.getOrDefault(a.getCourse().getId(), "Unknown")
                        : "Unknown";
                sb.append("• ").append(a.getTitle())
                  .append(" (Course: ").append(courseTitle).append(")")
                  .append(" | Marks: ").append(a.getTotalMarks() != null ? a.getTotalMarks() : "-")
                  .append(" | Deadline: ").append(a.getDeadline() != null ? a.getDeadline() : "Not set").append("\n");
            }
        }
    }

    private void appendWeeklyTimetable(StringBuilder sb,
                                       String heading,
                                       List<Timetable> timetables,
                                       String emptyMessage) {
        String today = LocalDate.now().getDayOfWeek().name();
        sb.append("\n--- ").append(heading).append(" (Today is ").append(today).append(") ---\n");
        if (timetables.isEmpty()) {
            sb.append(emptyMessage);
        } else {
            String currentDay = "";
            for (Timetable t : timetables) {
                String day = t.getDayOfWeek() != null ? t.getDayOfWeek() : "";
                if (!day.equals(currentDay)) {
                    currentDay = day;
                    sb.append("\n[").append(currentDay);
                    if (currentDay.equals(today)) sb.append(" - TODAY");
                    sb.append("]\n");
                }
                sb.append("• ").append(t.getCourse() != null ? t.getCourse().getTitle() : "?")
                  .append(" | ").append(t.getStartTime()).append("-").append(t.getEndTime())
                  .append(" | Room: ").append(t.getRoom() != null ? t.getRoom() : "-").append("\n");
            }
        }
    }

    private void appendEventsAndAnnouncements(StringBuilder sb, String role) {
        // Upcoming Events
        List<Event> events = eventRepository.findTop5ByEventDateAfterOrderByEventDateAsc(LocalDateTime.now());
        if (!events.isEmpty()) {
            sb.append("\n--- Upcoming Events ---\n");
            for (Event e : events) {
                sb.append("• ").append(e.getTitle())
                  .append(" (").append(e.getEventDate() != null ? e.getEventDate() : "TBD").append(")\n");
            }
        }

        // Role-filtered Announcements
        List<Announcement> announcements = ("ALL".equals(role)
                ? announcementRepository.findAllByOrderByCreatedAtDesc()
                : announcementRepository.findByTargetRoleOrTargetRoleOrderByCreatedAtDesc(role, "ALL"))
                .stream()
                .limit(5)
                .toList();
        if (!announcements.isEmpty()) {
            sb.append("\n--- Recent Announcements ---\n");
            for (Announcement a : announcements) {
                sb.append("• ").append(a.getTitle()).append(": ").append(a.getContent() != null ? a.getContent() : "").append("\n");
            }
        }
    }
}
