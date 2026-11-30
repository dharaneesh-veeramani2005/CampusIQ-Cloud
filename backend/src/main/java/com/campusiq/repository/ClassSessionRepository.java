package com.campusiq.repository;
import com.campusiq.domain.*;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ClassSessionRepository extends JpaRepository<ClassSession, Long> {
    List<ClassSession> findByOfferingIdOrderBySessionDateDescPeriodDesc(Long offeringId);
}
