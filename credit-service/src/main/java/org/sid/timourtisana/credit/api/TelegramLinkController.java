package org.sid.timourtisana.credit.api;

import org.sid.timourtisana.credit.domain.TelegramAccountLink;
import org.sid.timourtisana.credit.repository.TelegramAccountLinkRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.server.ResponseStatusException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/")
public class TelegramLinkController {
    private final TelegramAccountLinkRepository repository;
    private final String internalToken;
    private static final String ALPHABET="ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private final SecureRandom random=new SecureRandom();
    public TelegramLinkController(TelegramAccountLinkRepository repository,
            @Value("${app.telegram.internal-token:}") String internalToken) {
        this.repository=repository;this.internalToken=internalToken;
    }
    @PostMapping("/api/credits/telegram/link-code")
    @PreAuthorize("hasRole('CLIENT')")
    public Map<String,Object> createCode(Authentication auth) {
        String code=randomCode();
        repository.save(new TelegramAccountLink(code,auth.getName(),Instant.now().plusSeconds(600)));
        return Map.of("code",code,"expiresInSeconds",600);
    }
    @PostMapping("/internal/telegram/associate")
    public Map<String,String> associate(@RequestHeader("X-Telegram-Internal-Token") String token,
                                        @Valid @RequestBody AssociateRequest request) {
        checkToken(token);
        TelegramAccountLink link=repository.findByLinkCode(request.linkCode())
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Code de liaison invalide."));
        if(link.expired()) throw new ResponseStatusException(HttpStatus.GONE,"Code de liaison expiré.");
        if(link.isLinked()) throw new ResponseStatusException(HttpStatus.CONFLICT,"Ce code de liaison a déjà été utilisé.");
        try { link.associate(request.telegramChatId()); }
        catch(IllegalStateException ex) { throw new ResponseStatusException(HttpStatus.CONFLICT,ex.getMessage()); }
        repository.save(link);
        return Map.of("status","linked","ownerSubject",link.getOwnerSubject());
    }
    private void checkToken(String token) {
        if(internalToken.isBlank() || !java.security.MessageDigest.isEqual(internalToken.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                token.getBytes(java.nio.charset.StandardCharsets.UTF_8)))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Internal token invalid.");
    }
    private String randomCode(){StringBuilder b=new StringBuilder();for(int i=0;i<8;i++)b.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));return b.toString();}
    public record AssociateRequest(@NotBlank @Size(max=12) String linkCode, @NotBlank @Size(max=80) String telegramChatId) {}
}