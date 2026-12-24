package org.sid.timourtisana.notification.repository;
import org.sid.timourtisana.notification.domain.NotificationRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface NotificationRepository extends JpaRepository<NotificationRecord,Long> {
    boolean existsByEventId(String eventId);
    List<NotificationRecord> findByOwnerSubjectOrderByCreatedAtDesc(String ownerSubject);
}