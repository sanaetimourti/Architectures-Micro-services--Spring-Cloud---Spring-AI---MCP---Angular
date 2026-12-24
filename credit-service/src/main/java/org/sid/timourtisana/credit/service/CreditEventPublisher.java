package org.sid.timourtisana.credit.service;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class CreditEventPublisher {
    private final KafkaTemplate<String, CreditEvent> kafka;
    public CreditEventPublisher(KafkaTemplate<String, CreditEvent> kafka) { this.kafka = kafka; }
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void afterCommit(CreditEvent event) {
        kafka.send("credit.events", event.reference(), event);
    }
}