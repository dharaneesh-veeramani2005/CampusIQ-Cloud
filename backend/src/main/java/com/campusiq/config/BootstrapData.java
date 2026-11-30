package com.campusiq.config;

import com.campusiq.domain.*;
import com.campusiq.repository.*;
import com.campusiq.service.AuthService;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component @RequiredArgsConstructor
public class BootstrapData implements ApplicationRunner {
    private final UserRepository users; private final DepartmentRepository departments;
    private final StudentRepository students; private final FacultyRepository faculty;
    private final CourseRepository courses; private final OfferingRepository offerings;
    private final EnrollmentRepository enrollments; private final ClassSessionRepository sessions;
    private final AttendanceRepository attendance; private final AssignmentRepository assignments;
    private final SubmissionRepository submissions; private final AcademicRecordRepository records;
    private final PasswordEncoder passwords; private final Environment environment;
    private final AnnouncementRepository announcements;
    private final PersonalTaskRepository tasks;
    @Value("${app.bootstrap-email:}") private String email;
    @Value("${app.bootstrap-password:}") private String password;
    @Override @Transactional
    public void run(ApplicationArguments args) {
        boolean demo=Arrays.asList(environment.getActiveProfiles()).contains("demo");
        if (users.count()>0) return;
        if (!demo) {
            if (email.isBlank() || password.isBlank()) throw new IllegalStateException("Empty database: provide BOOTSTRAP_ADMIN_EMAIL and BOOTSTRAP_ADMIN_PASSWORD for the first start.");
            AuthService.validatePassword(password);
            if (!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) throw new IllegalStateException("Invalid bootstrap email");
            user("Campus Administrator",email,password,Role.ADMIN);
            return;
        }
        user("Alex Morgan","admin@campusiq.local","CampusDemo!2026",Role.ADMIN);
        var d=new Department(); d.setCode("CSE"); d.setName("Computer Science"); departments.save(d);
        var f=new Faculty(); f.setUser(user("Dr. Priya Raman","faculty@campusiq.local","CampusDemo!2026",Role.FACULTY)); f.setDepartment(d); f.setEmployeeNumber("FAC-101"); faculty.save(f);
        var other=new Faculty(); other.setUser(user("Dr. Arun Kumar","faculty2@campusiq.local","CampusDemo!2026",Role.FACULTY)); other.setDepartment(d); other.setEmployeeNumber("FAC-102"); faculty.save(other);
        var s=new Student(); s.setUser(user("Dharan","student@campusiq.local","CampusDemo!2026",Role.STUDENT)); s.setDepartment(d); s.setRollNumber("CSE-2027-001"); students.save(s);
        var peer=new Student(); peer.setUser(user("Meera S","student2@campusiq.local","CampusDemo!2026",Role.STUDENT)); peer.setDepartment(d); peer.setRollNumber("CSE-2027-002"); students.save(peer);
        var java=course("CS301","Java & Application Development",4,d);
        var db=course("CS302","Database Management Systems",3,d);
        var cloud=course("CS303","Cloud Computing",3,d);
        var o=offering(java,f); var o2=offering(db,f); offering(cloud,other);
        var e=enrollment(o,s); var p=enrollment(o,peer); enrollment(o2,s); enrollment(o2,peer);
        var today=LocalDate.now(Clock.systemUTC());
        for (int i=1;i<=12;i++) {
            var session=new ClassSession(); session.setOffering(o); session.setSessionDate(today.minusDays(i)); session.setPeriod(1); sessions.save(session);
            mark(session,e,i<=9?AttendanceStatus.PRESENT:AttendanceStatus.ABSENT);
            mark(session,p,i<=6?AttendanceStatus.PRESENT:AttendanceStatus.ABSENT);
        }
        var a=new Assignment(); a.setOffering(o); a.setTitle("Build a RESTful student directory");
        a.setDescription("Create a Spring Boot REST API with validated DTOs, service-layer business logic and repository persistence. Explain your endpoint design and include test results in your submission.");
        a.setDueDate(today.plusDays(7)); a.setMaxScore(100); assignments.save(a);
        var past=new Assignment(); past.setOffering(o); past.setTitle("Object-oriented design review"); past.setDescription("Explain encapsulation, inheritance and composition using a university domain example."); past.setDueDate(today.minusDays(1)); past.setMaxScore(100); assignments.save(past);
        var sub=new Submission(); sub.setAssignment(past); sub.setEnrollment(e); sub.setContent("Student and Faculty share account identity; enrollment composes a student with a course offering. Encapsulation protects the academic record from invalid scores."); sub.setSubmittedAt(today.minusDays(2).atTime(15,0)); sub.setScore(82); sub.setFeedback("Good separation of responsibilities. Add a class diagram next time."); submissions.save(sub);
        record(e,"Midterm",78); record(e,"Lab assessment",86); record(p,"Midterm",43);
        var notice=new Announcement();notice.setAuthor(users.findByEmail("admin@campusiq.local").orElseThrow());
        notice.setTitle("Your connected campus starts here");
        notice.setBody("Demo announcement: explore the planner, follow class deadlines, and use Learning analytics to understand academic progress. This workspace contains sample academic data.");
        announcements.save(notice);
        var classNotice=new Announcement();classNotice.setAuthor(f.getUser());classNotice.setOffering(o);
        classNotice.setTitle("REST API workshop: bring your questions");
        classNotice.setBody("Demo class notice: review validation, HTTP status codes and service-layer design before our next Java lab. Your assignment brief is available in the course workspace.");
        announcements.save(classNotice);
        for(var who:List.of("admin","faculty","student")) {
            var owner=users.findByEmail(who+"@campusiq.local").orElseThrow();
            for(int index=0;index<2;index++) {
                var task=new PersonalTask();task.setOwner(owner);task.setDueDate(today.plusDays(index));
                task.setTitle(index==0?"Review this week's academic priorities":"Prepare questions for the next class review");
                task.setPriority(index==0?"HIGH":"MEDIUM");tasks.save(task);
            }
        }
    }
    private User user(String name,String email,String password,Role role) {
        var u=new User(); u.setName(name); u.setEmail(email.toLowerCase(Locale.ROOT)); u.setPasswordHash(passwords.encode(password)); u.setRole(role); u.setActive(true); return users.save(u);
    }
    private Course course(String code,String name,int credits,Department d) { var c=new Course(); c.setCode(code);c.setName(name);c.setCredits(credits);c.setDepartment(d);return courses.save(c); }
    private Offering offering(Course c,Faculty f) { var o=new Offering();o.setCourse(c);o.setFaculty(f);o.setTerm("2026–27 / Semester 5");o.setSection("A");return offerings.save(o); }
    private Enrollment enrollment(Offering o,Student s) { var e=new Enrollment();e.setOffering(o);e.setStudent(s);return enrollments.save(e); }
    private void mark(ClassSession s,Enrollment e,AttendanceStatus status) { var a=new Attendance();a.setSession(s);a.setEnrollment(e);a.setStatus(status);attendance.save(a); }
    private void record(Enrollment e,String name,int score) { var r=new AcademicRecord();r.setEnrollment(e);r.setAssessment(name);r.setScore(score);r.setMaxScore(100);records.save(r); }
}
