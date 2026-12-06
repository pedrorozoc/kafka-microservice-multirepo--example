package com.bistro.reservations.controller;

import com.bistro.reservations.model.Reservation;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface CreatedReservationMapper {
    CreatedReservationResponse toResponse(Reservation reservation);
}
