package org.sid.timourtisana.credit.service;

import org.sid.timourtisana.credit.api.CreditDtos.*;
import org.sid.timourtisana.credit.domain.*;
import org.sid.timourtisana.credit.repository.CreditRequestRepository;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class CreditService {
    private final CreditRequestRepository repository;
    private final KafkaTemplate<String, CreditEvent> kafka;
    public CreditService(CreditRequestRepository repository, KafkaTemplate<String, CreditEvent> kafka) {
        this.repository = repository; this.kafka = kafka;
    }
    @Transactional
    public CreditResponse create(CreateCreditRequest input, String owner, String channel) {
        CreditRequest saved = repository.save(new CreditRequest("CR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                owner, input.amount(), input.durationMonths(), channel));
        publish(saved, "CREDIT_CREATED");
        return toResponse(saved);
    }
    @Transactional
    public CreditResponse decide(String reference, DecisionRequest input) {
        CreditRequest request = repository.findByReference(reference)
                .orElseThrow(() -> new IllegalArgumentException("Demande introuvable: " + reference));
        request.decide(input.decision() == Decision.ACCEPT ? CreditStatus.ACCEPTED : CreditStatus.REJECTED, input.reason());
        CreditRequest saved = repository.save(request);
        publish(saved, "CREDIT_DECIDED");
        return toResponse(saved);
    }
    @Transactional(readOnly = true)
    public List<CreditResponse> mine(String owner) {
        return repository.findByOwnerSubjectOrderByCreatedAtDesc(owner).stream().map(this::toResponse).toList();
    }
    @Transactional(readOnly = true)
    public List<CreditResponse> all(Instant from, Instant to) {
        Instant start = from == null ? Instant.EPOCH : from;
        Instant end = to == null ? Instant.now().plusSeconds(1) : to;
        return repository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(start, end).stream().map(this::toResponse).toList();
    }
    @Transactional(readOnly = true)
    public DashboardResponse dashboard(Instant from, Instant to) {
        Instant start = from == null ? Instant.EPOCH : from;
        Instant end = to == null ? Instant.now().plusSeconds(1) : to;
        long pending = repository.countByStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(CreditStatus.PENDING,start,end);
        long accepted = repository.countByStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(CreditStatus.ACCEPTED,start,end);
        long rejected = repository.countByStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(CreditStatus.REJECTED,start,end);
        List<CreditRequest> treated = repository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(start,end).stream()
                .filter(r -> r.getDecidedAt() != null).toList();
        double avg = treated.stream().mapToLong(r -> java.time.Duration.between(r.getCreatedAt(),r.getDecidedAt()).toSeconds()).average().orElse(0) / 3600.0;
        return new DashboardResponse(pending, accepted, rejected, avg);
    }
    private void publish(CreditRequest r, String type) {
        CreditEvent event = new CreditEvent(UUID.randomUUID().toString(), type, r.getReference(), r.getOwnerSubject(),
                r.getStatus().name(), r.getChannel(), Instant.now());
        kafka.send("credit.events", r.getReference(), event);
    }
    private CreditResponse toResponse(CreditRequest r) {
        return new CreditResponse(r.getReference(), r.getOwnerSubject(), r.getAmount(), r.getDurationMonths(),
                r.getStatus().name(), r.getDecisionReason(), r.getChannel(), r.getCreatedAt(), r.getDecidedAt());
    }
}