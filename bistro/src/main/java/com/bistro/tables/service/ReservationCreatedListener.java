package com.bistro.tables.service;

import com.bistro.tables.events.TableAssigned;
import com.bistro.tables.events.TableRequested;
import com.bistro.tables.events.TableUnavailable;
import com.bistro.tables.idempotency.ProcessedEvent;
import com.bistro.tables.idempotency.ProcessedEventrepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@Slf4j
@RequiredArgsConstructor

public class ReservationCreatedListener {
    private final TableCatalog tableCatalog;


    private final ApplicationEventPublisher applicationEventPublisher;
    private final ProcessedEventrepository processedEventrepository;


    @ApplicationModuleListener
    public void onReservationCreated(TableRequested event) {
        log.info("Procesando evento de reserva creada: {}", event.reservationId());
        if(processedEventrepository.existsById(event.reservationId())){
            log.info("Reserva {} ya procesada, se ignora el evento repetido", event.reservationId());
            return;
        }

        tableCatalog.assignTableFor(event.partySize()).ifPresentOrElse(
                table -> {
                    log.info("Reserva {} -> mesa {} (ID {}, {} lugares) asignada",
                            event.reservationId(), table.getTableNumber(), table.getId(), table.getCapacity());
                    applicationEventPublisher.publishEvent(new TableAssigned(
                            event.reservationId(),
                            table.getId(),
                            table.getTableNumber(),
                            LocalDateTime.now()
                    ));
                    //kafkaTemplate.send("table-assigned", String.valueOf(event.reservationId()),assigned);
                },
                ()-> {
                    log.info("Reserva {} -> sin mesa para {} personas",
                            event.reservationId(), event.partySize());
                    applicationEventPublisher.publishEvent(new TableUnavailable(
                            event.reservationId(),
                            "No hay mesas disponibles para "+event.partySize()+" personas",
                            LocalDateTime.now()
                    ));
                }
        );
        processedEventrepository.save(new ProcessedEvent(event.reservationId()));
    }
}
