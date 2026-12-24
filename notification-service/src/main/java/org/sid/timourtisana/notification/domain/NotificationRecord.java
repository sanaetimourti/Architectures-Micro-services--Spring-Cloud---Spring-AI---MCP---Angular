package org.sid.timourtisana.notification.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="notifications", uniqueConstraints=@UniqueConstraint(name="uk_notification_event", columnNames="eventId"),
       indexes=@Index(name="idx_notification_owner_created", columnList="ownerSubject,createdAt"))
public class NotificationRecord {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, unique=true, length=80) private String eventId;
    @Column(nullable=false, length=160) private String ownerSubject;
    @Column(nullable=false, length=40) private String creditReference;
    @Column(nullable=false, length=40) private String eventType;
    @Column(nullable=false, length=1000) private String message;
    @Column(nullable=false) private Instant createdAt;
    protected NotificationRecord() {}
    public NotificationRecord(String eventId,String ownerSubject,String creditReference,String eventType,String message) {
        this.eventId=eventId; this.ownerSubject=ownerSubject; this.creditReference=creditReference;
        this.eventType=eventType; this.message=message; this.createdAt=Instant.now();
    }
    public Long getId(){return id;} public String getEventId(){return eventId;}
    public String getOwnerSubject(){return ownerSubject;} public String getCreditReference(){return creditReference;}
    public String getEventType(){return eventType;} public String getMessage(){return message;}
    public Instant getCreatedAt(){return createdAt;}
}