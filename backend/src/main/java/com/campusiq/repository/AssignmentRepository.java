package com.campusiq.repository;
import com.campusiq.domain.*;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
    List<Assignment> findByOfferingIdOrderByDueDateDesc(Long offeringId);
}
