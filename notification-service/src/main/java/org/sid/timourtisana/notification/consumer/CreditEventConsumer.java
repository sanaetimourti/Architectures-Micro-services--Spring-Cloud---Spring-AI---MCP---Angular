package org.sid.timourtisana.notification.consumer;

import org.sid.timourtisana.notification.domain.NotificationRecord;
import org.sid.timourtisana.notification.repository.NotificationRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CreditEventConsumer {
    private final NotificationRepository repository;
    public CreditEventConsumer(NotificationRepository repository) { this.repository=repository; }

    @KafkaListener(topics="credit.events", groupId="notification-service")
    @Transactional
    public void consume(CreditEvent event) {
        if (event == null || event.eventId() == null || event.ownerSubject() == null) return;
        if (repository.existsByEventId(event.eventId())) return;
        String message = "Votre demande " + event.reference() + " : " +
                ( "CREDIT_DECIDED".equals(event.eventType())
                    ? ("décision " + event.status().toLowerCase() + ".")
                    : "demande enregistrée, statut en attente.");
        try {
            repository.saveAndFlush(new NotificationRecord(event.eventId(),event.ownerSubject(),event.reference(),event.eventType(),message));
        } catch (DataIntegrityViolationException duplicate) {
            // The unique database constraint is the final protection against concurrent re-delivery.
        }
    }
}