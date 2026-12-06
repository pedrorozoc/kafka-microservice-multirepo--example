package com.bistro.reservations.events;

import org.springframework.modulith.events.Externalized;

import java.time.LocalDateTime;
import java.util.UUID;

@Externalized("reservation-rejected::#{#this.reservationId()}")
public record ReservationRejected(
        UUID reservationId,
        String customerEmail,
        String reason,
        LocalDateTime occuredAt
) {
}
