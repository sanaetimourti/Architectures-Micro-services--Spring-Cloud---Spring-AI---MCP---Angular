package org.sid.timourtisana.notification.consumer;
import java.time.Instant;
public record CreditEvent(String eventId,String eventType,String reference,String ownerSubject,String status,String channel,Instant occurredAt) {}