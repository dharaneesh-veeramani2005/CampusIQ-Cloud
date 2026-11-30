package com.campusiq.repository;
import com.campusiq.domain.*;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AcademicRecordRepository extends JpaRepository<AcademicRecord, Long> {
    List<AcademicRecord> findByEnrollmentId(Long enrollmentId);
    Optional<AcademicRecord> findByEnrollmentIdAndAssessment(Long enrollmentId, String assessment);
}
