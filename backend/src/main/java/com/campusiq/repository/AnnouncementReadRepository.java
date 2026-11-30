package com.campusiq.repository;
import com.campusiq.domain.AnnouncementRead;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface AnnouncementReadRepository extends JpaRepository<AnnouncementRead,Long> {
    boolean existsByAnnouncementIdAndReaderId(long announcementId, long readerId);
    @Query("select r.announcement.id from AnnouncementRead r where r.reader.id=:readerId and r.announcement.id in :ids")
    List<Long> readIds(@Param("readerId") long readerId, @Param("ids") List<Long> ids);
}
