package com.bistro.notifications.events;

import java.time.LocalDateTime;
import java.util.UUID;

public record ReservationCancelled(
    UUID reservationId,
    String customerEmail,
    LocalDateTime occuredAt

) {
}
