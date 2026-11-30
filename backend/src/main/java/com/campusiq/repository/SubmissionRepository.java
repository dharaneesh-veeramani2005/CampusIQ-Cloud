package com.campusiq.repository;
import com.campusiq.domain.*;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SubmissionRepository extends JpaRepository<Submission, Long> {
    List<Submission> findByAssignmentId(Long assignmentId);
    List<Submission> findByEnrollmentId(Long enrollmentId);
    Optional<Submission> findByAssignmentIdAndEnrollmentId(Long assignmentId, Long enrollmentId);
}
