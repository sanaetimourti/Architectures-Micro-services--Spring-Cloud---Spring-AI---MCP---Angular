package org.sid.timourtisana.credit.domain;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class CreditRequestTest {
    @Test
    void newRequestStartsPendingAndCanBeAcceptedOnce() {
        CreditRequest request = new CreditRequest("CR-TEST0001", "client-1",
                new BigDecimal("12000.00"), 24, "ANGULAR");

        assertEquals(CreditStatus.PENDING, request.getStatus());
        request.decide(CreditStatus.ACCEPTED, "Dossier complet");
        assertEquals(CreditStatus.ACCEPTED, request.getStatus());
        assertEquals("Dossier complet", request.getDecisionReason());
        assertNotNull(request.getDecidedAt());
        assertThrows(IllegalStateException.class,
                () -> request.decide(CreditStatus.REJECTED, "Deuxième décision"));
    }

    @Test
    void decisionRequiresReasonAndCannotBePending() {
        CreditRequest request = new CreditRequest("CR-TEST0002", "client-1",
                new BigDecimal("5000.00"), 12, "TELEGRAM");

        assertThrows(IllegalArgumentException.class,
                () -> request.decide(CreditStatus.ACCEPTED, " "));
        assertThrows(IllegalArgumentException.class,
                () -> request.decide(CreditStatus.PENDING, "Motif"));
        assertEquals(CreditStatus.PENDING, request.getStatus());
    }
}
