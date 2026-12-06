package com.bistro.reservations.events;

import org.springframework.modulith.events.Externalized;

import java.time.LocalDateTime;
import java.util.UUID;

@Externalized("reservation-cancelled::#{#this.reservationId()}")
public record ReservationCancelled(
    UUID reservationId,
    String customerEmail,
    LocalDateTime occuredAt

) {
}
