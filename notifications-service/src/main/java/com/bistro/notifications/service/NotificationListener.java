package com.bistro.notifications.service;


import com.bistro.notifications.events.ReservationCancelled;
import com.bistro.notifications.events.ReservationConfirmatedV2;
import com.bistro.notifications.events.ReservationRejected;
import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@KafkaListener (topics = {"reservation-confirmed-v2","reservation-rejected", "reservation-cancelled"}, groupId = "notifications")
public class NotificationListener {

    private final NotificationService notificationService;

    @KafkaHandler
    public void onConfirmed(ReservationConfirmatedV2 event){
        //throw new RuntimeException("Fallo simulado al procesar la confirmación");
        notificationService.notifyConfirmed(event.customerEmail(),event.reservationId(),
                event.customerName(),event.assignedTable());
    }

    @KafkaHandler
    public void onRejected(ReservationRejected event){
        notificationService.notifyRejected(event.customerEmail(),event.reservationId(),event.reason());
    }

    @KafkaHandler
    public void onCancelled(ReservationCancelled event){
        notificationService.notifyCancelled(event.customerEmail(),event.reservationId());
    }
}
