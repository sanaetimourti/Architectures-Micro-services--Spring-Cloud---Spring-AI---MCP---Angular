package org.sid.timourtisana.credit.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.sid.timourtisana.credit.api.CreditDtos.CreateCreditRequest;
import org.sid.timourtisana.credit.api.CreditDtos.CreditResponse;
import org.sid.timourtisana.credit.repository.TelegramAccountLinkRepository;
import org.sid.timourtisana.credit.service.CreditService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/internal/telegram/credits")
public class TelegramCreditToolController {
    private final TelegramAccountLinkRepository links;
    private final CreditService credits;
    private final String internalToken;
    public TelegramCreditToolController(TelegramAccountLinkRepository links,CreditService credits,
            @Value("${app.telegram.internal-token:}") String internalToken) {
        this.links=links;this.credits=credits;this.internalToken=internalToken;
    }
    @PostMapping("/create")
    public CreditResponse create(@RequestHeader("X-Telegram-Internal-Token") String token,
                                 @Valid @RequestBody TelegramCreditRequest request) {
        checkToken(token);
        if(!"CONFIRM".equals(request.confirmation()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Une confirmation explicite est obligatoire.");
        var link=links.findByTelegramChatId(request.telegramChatId())
                .orElseThrow(()->new ResponseStatusException(HttpStatus.FORBIDDEN,"Compte Telegram non associé."));
        return credits.create(new CreateCreditRequest(request.amount(),request.durationMonths()),link.getOwnerSubject(),"TELEGRAM");
    }
    private void checkToken(String token) {
        if(internalToken.isBlank() || !MessageDigest.isEqual(internalToken.getBytes(StandardCharsets.UTF_8),token.getBytes(StandardCharsets.UTF_8)))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Internal token invalid.");
    }
    public record TelegramCreditRequest(@NotBlank @Size(max=80) String telegramChatId,
                                        @NotNull @DecimalMin("100.00") @Digits(integer=13,fraction=2) BigDecimal amount,
                                        @NotNull @Min(1) @Max(360) Integer durationMonths,
                                        @NotBlank String confirmation) {}
}