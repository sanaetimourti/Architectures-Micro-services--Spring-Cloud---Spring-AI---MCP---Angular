package org.sid.timourtisana.notification.consumer;

import org.junit.jupiter.api.Test;
import org.sid.timourtisana.notification.repository.NotificationRepository;
import java.time.Instant;
import static org.mockito.Mockito.*;

class CreditEventConsumerTest {
    @Test
    void duplicateEventIsIgnored() {
        NotificationRepository repository = mock(NotificationRepository.class);
        when(repository.existsByEventId("event-1")).thenReturn(true);
        CreditEventConsumer consumer = new CreditEventConsumer(repository);

        consumer.consume(new CreditEvent("event-1", "CREDIT_DECIDED", "CR-1",
                "client-1", "ACCEPTED", "ANGULAR", Instant.now()));

        verify(repository).existsByEventId("event-1");
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void newDecisionEventCreatesOneNotification() {
        NotificationRepository repository = mock(NotificationRepository.class);
        when(repository.existsByEventId("event-2")).thenReturn(false);
        CreditEventConsumer consumer = new CreditEventConsumer(repository);

        consumer.consume(new CreditEvent("event-2", "CREDIT_DECIDED", "CR-2",
                "client-2", "REJECTED", "TELEGRAM", Instant.now()));

        verify(repository).saveAndFlush(argThat(n ->
                n.getEventId().equals("event-2") &&
                n.getOwnerSubject().equals("client-2") &&
                n.getMessage().contains("rejected")));
    }
}
