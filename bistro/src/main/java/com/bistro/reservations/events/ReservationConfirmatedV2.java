package com.bistro.reservations.events;

import org.springframework.modulith.events.Externalized;

import java.time.LocalDateTime;
import java.util.UUID;

@Externalized("reservation-confirmed-v2::#{#this.reservationId()}")
public record ReservationConfirmatedV2(
    UUID reservationId,
    String customerEmail,
    String customerName,
    String assignedTable,
    LocalDateTime reservationTime,
    LocalDateTime occurredAt
){
}
