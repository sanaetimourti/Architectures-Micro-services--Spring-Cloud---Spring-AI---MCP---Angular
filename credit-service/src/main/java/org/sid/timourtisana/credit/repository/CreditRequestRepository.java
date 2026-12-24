package org.sid.timourtisana.credit.repository;

import org.sid.timourtisana.credit.domain.CreditRequest;
import org.sid.timourtisana.credit.domain.CreditStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface CreditRequestRepository extends JpaRepository<CreditRequest, Long> {
    Optional<CreditRequest> findByReference(String reference);
    List<CreditRequest> findByOwnerSubjectOrderByCreatedAtDesc(String ownerSubject);
    List<CreditRequest> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant from, Instant to);
    long countByStatusAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(CreditStatus status, Instant from, Instant to);
}