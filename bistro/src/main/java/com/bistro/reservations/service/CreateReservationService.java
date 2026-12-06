package com.bistro.reservations.service;

import com.bistro.reservations.events.ReservationCancelled;
import com.bistro.reservations.events.ReservationConfirmatedV2;
import com.bistro.reservations.events.ReservationRejected;
import com.bistro.reservations.history.ReservationStateChanged;
import com.bistro.reservations.model.Reservation;
import com.bistro.reservations.model.ReservationStatus;
import com.bistro.reservations.repository.ReservationRepository;
import com.bistro.tables.events.TableRequested;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly=true)
@Slf4j
public class CreateReservationService {
    private final ReservationRepository reservations;
    //Herramienta de spring para enviar a kafka
    private final ApplicationEventPublisher applicationEventPublisher;

    @Transactional
    public void confirm(UUID reservationId, Long tableId, String tableNumber) {
        Reservation reservation= reservations.findById(reservationId)
                .orElseThrow(()-> new IllegalArgumentException(
                        "Reserva no encontrada: "+ reservationId
                ));
        ReservationStatus previousStatus=reservation.getStatus();

        reservation.setStatus(ReservationStatus.CONFIRMED);
        reservation.setAssignedTableId(tableId);
        reservations.save(reservation);

        log.info("Reserva {} confirmada con mesa {}", reservation.getId(),tableNumber);





        ReservationConfirmatedV2 confirmatedV2 = new ReservationConfirmatedV2(
                reservation.getId(),
                reservation.getCustomerEmail(),
                reservation.getCustomerName(),
                tableNumber,
                reservation.getReservationTime(),
                LocalDateTime.now()
        );

        applicationEventPublisher.publishEvent(confirmatedV2);



        applicationEventPublisher.publishEvent(new ReservationStateChanged(
                reservation.getId(),
                previousStatus,
                reservation.getStatus(),
                LocalDateTime.now()
        ));

    }



    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Reservation create(String name, String email, LocalDateTime reservationTime, Integer partySize) {
        Reservation reservation = new Reservation(name, email, reservationTime, partySize);
        var saved=reservations.save(reservation);

        applicationEventPublisher.publishEvent(new TableRequested(
                saved.getId(),
                saved.getPartySize(),
                LocalDateTime.now()
        ));

        applicationEventPublisher.publishEvent(new ReservationStateChanged(
            saved.getId(),
null,
            ReservationStatus.PENDING,
            LocalDateTime.now()
        ));
        return saved;
    }

    @Transactional
    public void reject(UUID reservationId, String reason) {
        Reservation reservation=reservations.findById(reservationId)
                .orElseThrow(()-> new IllegalArgumentException("Reserva no encontrada: " + reservationId));

        ReservationStatus previousStatus=reservation.getStatus();
        reservation.setStatus(ReservationStatus.REJECTED);
        reservations.save(reservation);
        log.info("Reserva {} rejecida con mesa {}", reservation.getId(), reason);
        ReservationRejected event = new ReservationRejected(
                reservationId,reservation.getCustomerEmail(),
                reason,
                LocalDateTime.now()
        );
        applicationEventPublisher.publishEvent(event);

        applicationEventPublisher.publishEvent(new ReservationStateChanged(
                reservation.getId(),
                previousStatus,
                reservation.getStatus(),
                LocalDateTime.now()
        ));
    }

    @Transactional
    public void cancel(UUID reservationId) {
        Reservation reservation=reservations.findById(reservationId)
                .orElseThrow(()-> new IllegalArgumentException("Reserva no encontrada: " + reservationId));

        ReservationStatus previousStatus=reservation.getStatus();

        if( previousStatus==ReservationStatus.REJECTED ||previousStatus==ReservationStatus.CANCELLED){
            throw new IllegalStateException("No se puede cancelar una reserva que ya está en estado "+ previousStatus);
        }

        reservation.setStatus(ReservationStatus.CANCELLED);
        reservations.save(reservation);
        log.info("Reserva {} cancelada", reservation.getId());
        ReservationCancelled reservationCancelled   =new ReservationCancelled(
                reservation.getId(),
                reservation.getCustomerEmail(),
                LocalDateTime.now()
        );
        applicationEventPublisher.publishEvent(reservationCancelled);
        applicationEventPublisher.publishEvent(new ReservationStateChanged(
                reservation.getId(),
                previousStatus,
                reservation.getStatus(),
                LocalDateTime.now()
        ));
    }
}
