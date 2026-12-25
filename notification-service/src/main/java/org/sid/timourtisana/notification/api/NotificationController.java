package org.sid.timourtisana.notification.api;

import org.sid.timourtisana.notification.domain.NotificationRecord;
import org.sid.timourtisana.notification.repository.NotificationRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationRepository repository;
    public NotificationController(NotificationRepository repository) { this.repository=repository; }
    @GetMapping("/mine")
    @PreAuthorize("hasRole('CLIENT')")
    public List<NotificationRecord> mine(Authentication authentication) {
        return repository.findByOwnerSubjectOrderByCreatedAtDesc(authentication.getName());
    }
}