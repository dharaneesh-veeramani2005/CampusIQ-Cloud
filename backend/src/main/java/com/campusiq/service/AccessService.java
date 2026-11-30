package com.campusiq.service;

import com.campusiq.domain.*;
import com.campusiq.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service @RequiredArgsConstructor
public class AccessService {
    private final EnrollmentRepository enrollments;
    public long userId() { return Long.parseLong(SecurityContextHolder.getContext().getAuthentication().getName()); }
    public boolean admin() { return role(Role.ADMIN); }
    public boolean role(Role role) {
        return SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream().anyMatch(a->a.getAuthority().equals("ROLE_"+role));
    }
    public void manage(Offering offering) {
        if (!admin() && !(role(Role.FACULTY) && offering.getFaculty().getUser().getId()==userId())) denied();
    }
    public void view(Offering offering) {
        if (admin() || role(Role.FACULTY) && offering.getFaculty().getUser().getId()==userId()) return;
        if (role(Role.STUDENT) && enrollments.findByOfferingIdAndStudentUserId(offering.getId(),userId()).isPresent()) return;
        denied();
    }
    public void view(Enrollment enrollment) {
        if (role(Role.STUDENT)) {
            if (enrollment.getStudent().getUser().getId()!=userId()) denied();
        } else manage(enrollment.getOffering());
    }
    public static void denied() { throw new AccessDeniedException("Not permitted"); }
    public static <T> T require(JpaRepository<T,Long> repository,Long id) {
        return repository.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Record not found."));
    }
    public static void check(boolean condition,String message) {
        if (!condition) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,message);
    }
}
