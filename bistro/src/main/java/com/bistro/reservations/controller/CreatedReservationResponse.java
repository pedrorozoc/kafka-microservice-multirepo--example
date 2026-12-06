package com.bistro.reservations.controller;

import com.bistro.reservations.model.ReservationStatus;

import java.util.UUID;

public record CreatedReservationResponse(UUID reservationCode, ReservationStatus status) {
}
