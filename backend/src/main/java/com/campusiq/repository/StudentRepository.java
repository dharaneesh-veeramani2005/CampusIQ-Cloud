package com.campusiq.repository;
import com.campusiq.domain.*;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByUserId(Long userId);
}
