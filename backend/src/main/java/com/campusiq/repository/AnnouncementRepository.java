package com.campusiq.repository;
import com.campusiq.domain.Announcement;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface AnnouncementRepository extends JpaRepository<Announcement,Long> {
    @Query("select a from Announcement a where a.archived=false and (:admin=true or a.offering is null or a.offering.id in :ids) order by a.createdAt desc, a.id desc")
    List<Announcement> visible(@Param("admin") boolean admin, @Param("ids") List<Long> ids, Pageable page);
}
