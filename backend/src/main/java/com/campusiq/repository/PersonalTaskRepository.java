package com.campusiq.repository;
import com.campusiq.domain.PersonalTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import java.util.*;
public interface PersonalTaskRepository extends JpaRepository<PersonalTask,Long> {
    List<PersonalTask> findByOwnerIdOrderByCompletedAscDueDateAscIdAsc(long ownerId, Pageable page);
    Optional<PersonalTask> findByIdAndOwnerId(long id, long ownerId);
    long countByOwnerId(long ownerId);
}
