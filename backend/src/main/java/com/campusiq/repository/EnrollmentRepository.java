package com.campusiq.repository;
import com.campusiq.domain.*;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    List<Enrollment> findByStudentUserId(Long userId);
    List<Enrollment> findByOfferingId(Long offeringId);
    Optional<Enrollment> findByOfferingIdAndStudentUserId(Long offeringId, Long userId);
}
