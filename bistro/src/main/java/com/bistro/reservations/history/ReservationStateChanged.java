package com.bistro.reservations.history;

import com.bistro.reservations.model.ReservationStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record ReservationStateChanged(
        UUID reservationId,
        ReservationStatus previousStatus,
        ReservationStatus newStatus,
        LocalDateTime changedAt
) {
}
