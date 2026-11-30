package com.campusiq.service;

import com.campusiq.domain.*;
import com.campusiq.dto.*;
import com.campusiq.repository.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import static com.campusiq.service.AccessService.*;

@Service @RequiredArgsConstructor @Transactional @PreAuthorize("hasRole('ADMIN')")
public class AdminService {
    private final UserRepository users;
    private final StudentRepository students;
    private final FacultyRepository faculty;
    private final DepartmentRepository departments;
    private final CourseRepository courses;
    private final OfferingRepository offerings;
    private final EnrollmentRepository enrollments;
    private final PasswordEncoder passwords;
    private final AccessService access;
    @Transactional(readOnly=true)
    public Views.PageView<Views.UserView> users(int page,int size) {
        check(page>=0 && size>=1 && size<=100,"Page must be nonnegative and size between 1 and 100.");
        var result=users.findAll(PageRequest.of(page,size,Sort.by("id"))).map(Views::user);
        return new Views.PageView<>(result.getContent(),result.getTotalElements(),result.getTotalPages(),result.getNumber(),result.getSize(),result.isLast());
    }
    public Views.UserView createUser(Requests.UserCreate input) {
        check(input.role()!=Role.ADMIN,"Create student or faculty accounts here. Administrators are provisioned at bootstrap.");
        AuthService.validatePassword(input.password());
        var department=require(departments,input.departmentId());
        var u=new User(); u.setName(input.name().strip()); u.setEmail(input.email().strip().toLowerCase(Locale.ROOT));
        u.setRole(input.role()); u.setPasswordHash(passwords.encode(input.password())); u.setActive(true); users.save(u);
        if (u.getRole()==Role.STUDENT) {
            var s=new Student(); s.setUser(u); s.setDepartment(department); s.setRollNumber(input.identifier().strip()); students.save(s);
        } else {
            var f=new Faculty(); f.setUser(u); f.setDepartment(department); f.setEmployeeNumber(input.identifier().strip()); faculty.save(f);
        }
        return Views.user(u);
    }
    public Views.UserView updateUser(long id,Requests.UserUpdate input) {
        var u=require(users,id);
        if (u.getVersion()!=input.version()) throw new ResponseStatusException(HttpStatus.CONFLICT,"Record changed. Refresh first.");
        check(u.getRole()!=Role.ADMIN || input.active(),"Administrators cannot be disabled here.");
        u.setName(input.name().strip());
        if (u.isActive()!=input.active()) u.setTokenVersion(u.getTokenVersion()+1);
        u.setActive(input.active()); users.flush(); return Views.user(u);
    }
    @Transactional(readOnly=true)
    public List<Views.ProfileView> students() { return students.findAll(Sort.by("id")).stream().map(s->new Views.ProfileView(s.getId(),s.getUser().getId(),s.getUser().getName(),s.getUser().getEmail(),s.getDepartment().getId(),s.getDepartment().getName(),s.getRollNumber(),s.getUser().isActive())).toList(); }
    @Transactional(readOnly=true)
    public List<Views.ProfileView> faculty() { return faculty.findAll(Sort.by("id")).stream().map(f->new Views.ProfileView(f.getId(),f.getUser().getId(),f.getUser().getName(),f.getUser().getEmail(),f.getDepartment().getId(),f.getDepartment().getName(),f.getEmployeeNumber(),f.getUser().isActive())).toList(); }
    @Transactional(readOnly=true)
    public List<Views.DepartmentView> departments() { return departments.findAll(Sort.by("code")).stream().map(Views::department).toList(); }
    public Views.DepartmentView department(Long id,Requests.DepartmentWrite input) {
        var d=id==null?new Department():require(departments,id); d.setCode(input.code()); d.setName(input.name().strip());
        return Views.department(departments.saveAndFlush(d));
    }
    public void deleteDepartment(long id) { departments.delete(require(departments,id)); departments.flush(); }
    @Transactional(readOnly=true)
    public List<Views.CourseView> courses() { return courses.findAll(Sort.by("code")).stream().map(Views::course).toList(); }
    public Views.CourseView course(Long id,Requests.CourseWrite input) {
        var c=id==null?new Course():require(courses,id); c.setCode(input.code()); c.setName(input.name().strip());
        c.setCredits(input.credits()); c.setDepartment(require(departments,input.departmentId()));
        return Views.course(courses.saveAndFlush(c));
    }
    public void deleteCourse(long id) { courses.delete(require(courses,id)); courses.flush(); }
    public Views.OfferingView offering(Long id,Requests.OfferingWrite input) {
        var c=require(courses,input.courseId()); var f=require(faculty,input.facultyId());
        check(f.getUser().isActive(),"Faculty account is disabled.");
        var o=id==null?new Offering():require(offerings,id);
        if (id!=null) check(o.getCourse().getId().equals(input.courseId()) && o.getTerm().equals(input.term().strip()) && o.getSection().equals(input.section().strip()),
            "An existing offering's course, term and section cannot change; create a new offering instead.");
        o.setCourse(c); o.setFaculty(f); o.setTerm(input.term().strip()); o.setSection(input.section().strip());
        return Views.offering(offerings.saveAndFlush(o));
    }
    public void deleteOffering(long id) { offerings.delete(require(offerings,id)); offerings.flush(); }
    public Views.EnrollmentView enroll(long offeringId,Requests.EnrollmentWrite input) {
        var s=require(students,input.studentId()); check(s.getUser().isActive(),"Student account is disabled.");
        var e=new Enrollment(); e.setOffering(require(offerings,offeringId)); e.setStudent(s);
        return Views.enrollment(enrollments.saveAndFlush(e));
    }
    public void deleteEnrollment(long id) { enrollments.delete(require(enrollments,id)); enrollments.flush(); }
}
