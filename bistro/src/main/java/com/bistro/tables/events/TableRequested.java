package com.bistro.tables.events;

import java.time.LocalDateTime;
import java.util.UUID;

public record TableRequested(
        UUID reservationId,
        Integer partySize,
        LocalDateTime occuredAt
) {
}
