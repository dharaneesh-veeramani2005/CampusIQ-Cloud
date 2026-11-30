package com.campusiq.service;

import com.campusiq.domain.*;
import com.campusiq.dto.*;
import com.campusiq.repository.*;
import java.time.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import static com.campusiq.service.AccessService.*;

@Service @RequiredArgsConstructor @Transactional
public class AcademicService {
    private final OfferingRepository offerings;
    private final EnrollmentRepository enrollments;
    private final ClassSessionRepository sessions;
    private final AttendanceRepository attendance;
    private final AssignmentRepository assignments;
    private final SubmissionRepository submissions;
    private final AcademicRecordRepository records;
    private final StudentRepository students;
    private final FacultyRepository faculty;
    private final CourseRepository courses;
    private final AccessService access;
    @Transactional(readOnly=true)
    public List<Offering> visibleOfferings() {
        if (access.admin()) return offerings.findAll(Sort.by("id"));
        if (access.role(Role.FACULTY)) return offerings.findByFacultyUserId(access.userId());
        return enrollments.findByStudentUserId(access.userId()).stream().map(Enrollment::getOffering).toList();
    }
    @Transactional(readOnly=true)
    public List<Views.OfferingView> offerings() { return visibleOfferings().stream().map(Views::offering).toList(); }
    @Transactional(readOnly=true)
    public List<Views.EnrollmentView> roster(long offeringId) {
        var o=require(offerings,offeringId); access.view(o);
        if (access.role(Role.STUDENT)) return List.of(Views.enrollment(enrollments.findByOfferingIdAndStudentUserId(offeringId,access.userId()).orElseThrow()));
        return enrollments.findByOfferingId(offeringId).stream().map(Views::enrollment).toList();
    }
    @Transactional(readOnly=true)
    public List<Views.SessionView> sessions(long offeringId) {
        access.view(require(offerings,offeringId));
        return sessions.findByOfferingIdOrderBySessionDateDescPeriodDesc(offeringId).stream().map(Views::session).toList();
    }
    public Views.SessionView createSession(long offeringId,Requests.SessionWrite input) {
        var o=require(offerings,offeringId); access.manage(o);
        var s=new ClassSession(); s.setOffering(o); s.setSessionDate(input.sessionDate()); s.setPeriod(input.period());
        return Views.session(sessions.saveAndFlush(s));
    }
    @Transactional(readOnly=true)
    public List<Views.AttendanceView> attendance(long sessionId) {
        var s=require(sessions,sessionId); access.view(s.getOffering());
        return attendance.findBySessionId(sessionId).stream()
            .filter(a->!access.role(Role.STUDENT) || a.getEnrollment().getStudent().getUser().getId()==access.userId())
            .map(a->new Views.AttendanceView(a.getEnrollment().getId(),a.getEnrollment().getStudent().getUser().getName(),a.getStatus())).toList();
    }
    public void markAttendance(long sessionId,Requests.AttendanceWrite input) {
        var s=require(sessions,sessionId); access.manage(s.getOffering());
        var unique=new HashSet<Long>();
        for (var mark:input.marks()) {
            check(unique.add(mark.enrollmentId()),"Duplicate student in attendance request.");
            var e=require(enrollments,mark.enrollmentId());
            check(e.getOffering().getId().equals(s.getOffering().getId()),"Student is not enrolled in this class.");
            var a=attendance.findBySessionIdAndEnrollmentId(sessionId,e.getId()).orElseGet(Attendance::new);
            a.setSession(s); a.setEnrollment(e); a.setStatus(mark.status()); attendance.save(a);
        }
        attendance.flush();
    }
    @Transactional(readOnly=true)
    public List<Views.AssignmentView> assignments(long offeringId) {
        access.view(require(offerings,offeringId));
        return assignments.findByOfferingIdOrderByDueDateDesc(offeringId).stream().map(Views::assignment).toList();
    }
    public Views.AssignmentView assignment(long offeringId,Long assignmentId,Requests.AssignmentWrite input) {
        var o=require(offerings,offeringId); access.manage(o);
        var a=assignmentId==null?new Assignment():require(assignments,assignmentId);
        if (assignmentId!=null) {
            check(a.getOffering().getId().equals(offeringId),"Assignment belongs to a different class.");
            int highest=submissions.findByAssignmentId(assignmentId).stream().map(Submission::getScore).filter(Objects::nonNull).mapToInt(Integer::intValue).max().orElse(0);
            check(input.maxScore()>=highest,"Maximum score cannot be below a previously awarded score.");
        }
        a.setOffering(o); a.setTitle(input.title().strip()); a.setDescription(input.description().strip());
        a.setDueDate(input.dueDate()); a.setMaxScore(input.maxScore());
        return Views.assignment(assignments.saveAndFlush(a));
    }
    public void deleteAssignment(long id) {
        var a=require(assignments,id); access.manage(a.getOffering()); assignments.delete(a); assignments.flush();
    }
    @PreAuthorize("hasRole('STUDENT')")
    public Views.SubmissionView submit(long assignmentId,Requests.SubmissionWrite input) {
        var a=require(assignments,assignmentId); access.view(a.getOffering());
        check(!LocalDate.now(Clock.systemUTC()).isAfter(a.getDueDate()),"The submission deadline has passed (23:59 UTC on the due date).");
        var e=enrollments.findByOfferingIdAndStudentUserId(a.getOffering().getId(),access.userId()).orElseThrow();
        var s=submissions.findByAssignmentIdAndEnrollmentId(assignmentId,e.getId()).orElseGet(Submission::new);
        check(s.getScore()==null,"Graded submissions cannot be replaced.");
        s.setAssignment(a); s.setEnrollment(e); s.setContent(input.content().strip()); s.setSubmittedAt(LocalDateTime.now(Clock.systemUTC()));
        return Views.submission(submissions.saveAndFlush(s));
    }
    @Transactional(readOnly=true)
    public List<Views.SubmissionView> submissions(long assignmentId) {
        var a=require(assignments,assignmentId); access.view(a.getOffering());
        return submissions.findByAssignmentId(assignmentId).stream().filter(s->!access.role(Role.STUDENT) || s.getEnrollment().getStudent().getUser().getId()==access.userId()).map(Views::submission).toList();
    }
    public Views.SubmissionView grade(long id,Requests.Grade input) {
        var s=require(submissions,id); access.manage(s.getAssignment().getOffering());
        if (s.getVersion()!=input.version()) throw new ResponseStatusException(HttpStatus.CONFLICT,"Submission changed. Refresh before grading.");
        check(input.score()<=s.getAssignment().getMaxScore(),"Score cannot exceed assignment maximum.");
        s.setScore(input.score()); s.setFeedback(input.feedback().strip()); submissions.flush(); return Views.submission(s);
    }
    public Views.RecordView record(long enrollmentId,Requests.RecordWrite input) {
        var e=require(enrollments,enrollmentId); access.manage(e.getOffering());
        check(input.score()<=input.maxScore(),"Score cannot exceed maximum.");
        var r=records.findByEnrollmentIdAndAssessment(enrollmentId,input.assessment().strip()).orElseGet(AcademicRecord::new);
        r.setEnrollment(e); r.setAssessment(input.assessment().strip()); r.setScore(input.score()); r.setMaxScore(input.maxScore());
        return Views.record(records.saveAndFlush(r));
    }
    @Transactional(readOnly=true)
    public Views.AcademicView academic(long enrollmentId) {
        var e=require(enrollments,enrollmentId); access.view(e);
        var history=attendance.findByEnrollmentId(enrollmentId).stream().sorted(Comparator.comparing(a->a.getSession().getSessionDate()))
            .map(a->new Views.AttendanceHistory(a.getSession().getId(),a.getSession().getSessionDate(),a.getSession().getPeriod(),a.getStatus())).toList();
        return new Views.AcademicView(Views.enrollment(e),Views.offering(e.getOffering()),history,
            records.findByEnrollmentId(enrollmentId).stream().map(Views::record).toList(),
            submissions.findByEnrollmentId(enrollmentId).stream().map(Views::submission).toList());
    }
    @Transactional(readOnly=true)
    public Views.Dashboard dashboard() {
        var visible=visibleOfferings();
        var ids=visible.stream().map(Offering::getId).toList();
        long assignmentCount=ids.stream().mapToLong(id->assignments.findByOfferingIdOrderByDueDateDesc(id).size()).sum();
        var es=access.role(Role.STUDENT)?enrollments.findByStudentUserId(access.userId()):ids.stream().flatMap(id->enrollments.findByOfferingId(id).stream()).toList();
        long marked=es.stream().mapToLong(e->attendance.findByEnrollmentId(e.getId()).size()).sum();
        long studentCount=access.admin()?students.count():es.stream().map(e->e.getStudent().getId()).distinct().count();
        long facultyCount=access.admin()?faculty.count():visible.stream().map(o->o.getFaculty().getId()).distinct().count();
        String role=access.admin()?"ADMIN":access.role(Role.FACULTY)?"FACULTY":"STUDENT";
        return new Views.Dashboard(role,studentCount,facultyCount,access.admin()?courses.count():visible.stream().map(o->o.getCourse().getId()).distinct().count(),visible.size(),assignmentCount,marked);
    }
}
