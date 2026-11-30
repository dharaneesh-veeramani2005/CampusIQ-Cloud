package com.campusiq.repository;
import com.campusiq.domain.*;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface OfferingRepository extends JpaRepository<Offering, Long> {
    List<Offering> findByFacultyUserId(Long userId);
}
