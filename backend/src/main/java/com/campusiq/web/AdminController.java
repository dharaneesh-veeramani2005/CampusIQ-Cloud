package com.campusiq.web;
import com.campusiq.dto.*;
import com.campusiq.service.AdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
@RestController @RequestMapping("/api/admin") @RequiredArgsConstructor
public class AdminController {
    private final AdminService admin;
    @GetMapping("/users") public Views.PageView<Views.UserView> users(@RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="50") int size) { return admin.users(page,size); }
    @PostMapping("/users") @ResponseStatus(HttpStatus.CREATED) public Views.UserView user(@Valid @RequestBody Requests.UserCreate input) { return admin.createUser(input); }
    @PutMapping("/users/{id}") public Views.UserView user(@PathVariable long id,@Valid @RequestBody Requests.UserUpdate input) { return admin.updateUser(id,input); }
    @GetMapping("/students") public List<Views.ProfileView> students() { return admin.students(); }
    @GetMapping("/faculty") public List<Views.ProfileView> faculty() { return admin.faculty(); }
    @GetMapping("/departments") public List<Views.DepartmentView> departments() { return admin.departments(); }
    @PostMapping("/departments") @ResponseStatus(HttpStatus.CREATED) public Views.DepartmentView department(@Valid @RequestBody Requests.DepartmentWrite input) { return admin.department(null,input); }
    @PutMapping("/departments/{id}") public Views.DepartmentView department(@PathVariable long id,@Valid @RequestBody Requests.DepartmentWrite input) { return admin.department(id,input); }
    @DeleteMapping("/departments/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteDepartment(@PathVariable long id) { admin.deleteDepartment(id); }
    @GetMapping("/courses") public List<Views.CourseView> courses() { return admin.courses(); }
    @PostMapping("/courses") @ResponseStatus(HttpStatus.CREATED) public Views.CourseView course(@Valid @RequestBody Requests.CourseWrite input) { return admin.course(null,input); }
    @PutMapping("/courses/{id}") public Views.CourseView course(@PathVariable long id,@Valid @RequestBody Requests.CourseWrite input) { return admin.course(id,input); }
    @DeleteMapping("/courses/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteCourse(@PathVariable long id) { admin.deleteCourse(id); }
    @PostMapping("/offerings") @ResponseStatus(HttpStatus.CREATED) public Views.OfferingView offering(@Valid @RequestBody Requests.OfferingWrite input) { return admin.offering(null,input); }
    @PutMapping("/offerings/{id}") public Views.OfferingView offering(@PathVariable long id,@Valid @RequestBody Requests.OfferingWrite input) { return admin.offering(id,input); }
    @DeleteMapping("/offerings/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteOffering(@PathVariable long id) { admin.deleteOffering(id); }
    @PostMapping("/offerings/{id}/enrollments") @ResponseStatus(HttpStatus.CREATED) public Views.EnrollmentView enroll(@PathVariable long id,@Valid @RequestBody Requests.EnrollmentWrite input) { return admin.enroll(id,input); }
    @DeleteMapping("/enrollments/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void deleteEnrollment(@PathVariable long id) { admin.deleteEnrollment(id); }
}
