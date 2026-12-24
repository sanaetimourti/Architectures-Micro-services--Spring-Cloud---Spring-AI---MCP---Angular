package org.sid.timourtisana.credit.api;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;

public final class CreditDtos {
    private CreditDtos() {}
    public record CreateCreditRequest(@NotNull @DecimalMin("100.00") @Digits(integer=13,fraction=2) BigDecimal amount,
                                      @NotNull @Min(1) @Max(360) Integer durationMonths) {}
    public record DecisionRequest(@NotNull Decision decision, @NotBlank @Size(max=1000) String reason) {}
    public enum Decision { ACCEPT, REJECT }
    public record CreditResponse(String reference, String ownerSubject, BigDecimal amount, Integer durationMonths,
                                 String status, String decisionReason, String channel, Instant createdAt, Instant decidedAt) {}
    public record DashboardResponse(long pending, long accepted, long rejected, double averageDecisionHours) {}
}