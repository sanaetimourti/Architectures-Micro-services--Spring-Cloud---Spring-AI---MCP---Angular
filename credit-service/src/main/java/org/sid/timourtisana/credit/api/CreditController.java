package org.sid.timourtisana.credit.api;

import jakarta.validation.Valid;
import org.sid.timourtisana.credit.api.CreditDtos.*;
import org.sid.timourtisana.credit.service.CreditService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/credits")
public class CreditController {
    private final CreditService service;
    public CreditController(CreditService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CLIENT')")
    public CreditResponse create(@Valid @RequestBody CreateCreditRequest request, Authentication auth) {
        return service.create(request, auth.getName(), "ANGULAR");
    }
    @GetMapping("/mine")
    @PreAuthorize("hasRole('CLIENT')")
    public List<CreditResponse> mine(Authentication auth) { return service.mine(auth.getName()); }
    @GetMapping
    @PreAuthorize("hasRole('CONSEILLER')")
    public List<CreditResponse> all(@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) Instant from,
                                    @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return service.all(from,to);
    }
    @PostMapping("/{reference}/decision")
    @PreAuthorize("hasRole('CONSEILLER')")
    public CreditResponse decide(@PathVariable String reference, @Valid @RequestBody DecisionRequest request) {
        try { return service.decide(reference,request); }
        catch (IllegalArgumentException | IllegalStateException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage());
        }
    }
    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('CONSEILLER')")
    public DashboardResponse dashboard(@RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) Instant from,
                                       @RequestParam(required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return service.dashboard(from,to);
    }
}