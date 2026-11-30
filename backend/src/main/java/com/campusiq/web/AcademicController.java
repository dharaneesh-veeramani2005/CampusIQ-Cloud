package com.campusiq.web;
import com.campusiq.dto.*;
import com.campusiq.service.AcademicService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
@RestController @RequestMapping("/api") @RequiredArgsConstructor
public class AcademicController {
    private final AcademicService academic;
    @GetMapping("/dashboard") public Views.Dashboard dashboard() { return academic.dashboard(); }
    @GetMapping("/offerings") public List<Views.OfferingView> offerings() { return academic.offerings(); }
    @GetMapping("/offerings/{id}/enrollments") public List<Views.EnrollmentView> roster(@PathVariable long id) { return academic.roster(id); }
    @GetMapping("/offerings/{id}/sessions") public List<Views.SessionView> sessions(@PathVariable long id) { return academic.sessions(id); }
    @PostMapping("/offerings/{id}/sessions") @ResponseStatus(HttpStatus.CREATED) public Views.SessionView session(@PathVariable long id,@Valid @RequestBody Requests.SessionWrite input) { return academic.createSession(id,input); }
    @GetMapping("/sessions/{id}/attendance") public List<Views.AttendanceView> attendance(@PathVariable long id) { return academic.attendance(id); }
    @PutMapping("/sessions/{id}/attendance") @ResponseStatus(HttpStatus.NO_CONTENT) public void attendance(@PathVariable long id,@Valid @RequestBody Requests.AttendanceWrite input) { academic.markAttendance(id,input); }
    @GetMapping("/offerings/{id}/assignments") public List<Views.AssignmentView> assignments(@PathVariable long id) { return academic.assignments(id); }
    @PostMapping("/offerings/{id}/assignments") @ResponseStatus(HttpStatus.CREATED) public Views.AssignmentView assignment(@PathVariable long id,@Valid @RequestBody Requests.AssignmentWrite input) { return academic.assignment(id,null,input); }
    @PutMapping("/offerings/{id}/assignments/{assignmentId}") public Views.AssignmentView assignment(@PathVariable long id,@PathVariable long assignmentId,@Valid @RequestBody Requests.AssignmentWrite input) { return academic.assignment(id,assignmentId,input); }
    @DeleteMapping("/assignments/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteAssignment(@PathVariable long id) { academic.deleteAssignment(id); }
    @PutMapping("/assignments/{id}/submission") public Views.SubmissionView submit(@PathVariable long id,@Valid @RequestBody Requests.SubmissionWrite input) { return academic.submit(id,input); }
    @GetMapping("/assignments/{id}/submissions") public List<Views.SubmissionView> submissions(@PathVariable long id) { return academic.submissions(id); }
    @PutMapping("/submissions/{id}/grade") public Views.SubmissionView grade(@PathVariable long id,@Valid @RequestBody Requests.Grade input) { return academic.grade(id,input); }
    @GetMapping("/enrollments/{id}/academic") public Views.AcademicView academic(@PathVariable long id) { return academic.academic(id); }
    @PutMapping("/enrollments/{id}/records") public Views.RecordView record(@PathVariable long id,@Valid @RequestBody Requests.RecordWrite input) { return academic.record(id,input); }
}
