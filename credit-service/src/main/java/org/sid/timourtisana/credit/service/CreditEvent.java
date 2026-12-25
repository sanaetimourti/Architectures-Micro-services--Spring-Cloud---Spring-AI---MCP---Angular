package org.sid.timourtisana.credit.service;

import java.time.Instant;

public record CreditEvent(String eventId, String eventType, String reference, String ownerSubject,
                          String status, String channel, Instant occurredAt) {}