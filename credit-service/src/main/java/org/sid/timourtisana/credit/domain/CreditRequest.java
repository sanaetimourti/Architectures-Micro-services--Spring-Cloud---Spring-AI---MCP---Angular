package org.sid.timourtisana.credit.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "credit_requests", indexes = {
        @Index(name = "idx_credit_owner_created", columnList = "ownerSubject,createdAt"),
        @Index(name = "idx_credit_status", columnList = "status")
})
public class CreditRequest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true, length = 40)
    private String reference;
    @Column(nullable = false, length = 160)
    private String ownerSubject;
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;
    @Column(nullable = false)
    private Integer durationMonths;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private CreditStatus status = CreditStatus.PENDING;
    @Column(length = 1000)
    private String decisionReason;
    @Column(nullable = false, length = 20)
    private String channel;
    @Column(nullable = false)
    private Instant createdAt;
    private Instant decidedAt;

    protected CreditRequest() {}
    public CreditRequest(String reference, String ownerSubject, BigDecimal amount, Integer durationMonths, String channel) {
        this.reference = reference; this.ownerSubject = ownerSubject; this.amount = amount;
        this.durationMonths = durationMonths; this.channel = channel; this.status = CreditStatus.PENDING;
        this.createdAt = Instant.now();
    }
    public void decide(CreditStatus decision, String reason) {
        if (status != CreditStatus.PENDING) throw new IllegalStateException("Cette demande a déjà été traitée.");
        if (decision == CreditStatus.PENDING) throw new IllegalArgumentException("Décision invalide.");
        if (reason == null || reason.isBlank()) throw new IllegalArgumentException("Le motif est obligatoire.");
        this.status = decision; this.decisionReason = reason.trim(); this.decidedAt = Instant.now();
    }
    public Long getId(){return id;} public String getReference(){return reference;}
    public String getOwnerSubject(){return ownerSubject;} public BigDecimal getAmount(){return amount;}
    public Integer getDurationMonths(){return durationMonths;} public CreditStatus getStatus(){return status;}
    public String getDecisionReason(){return decisionReason;} public String getChannel(){return channel;}
    public Instant getCreatedAt(){return createdAt;} public Instant getDecidedAt(){return decidedAt;}
}