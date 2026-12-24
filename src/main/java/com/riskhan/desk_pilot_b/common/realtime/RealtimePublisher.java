package com.riskhan.desk_pilot_b.common.realtime;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Tells open browsers that something changed. The messages carry only a type and an id; the browser then loads the
 * data through the REST API, which checks permissions.
 */
@Component
@RequiredArgsConstructor
public class RealtimePublisher {

    private final ApplicationEventPublisher events;
    private final SimpMessagingTemplate messaging;

    public enum Type {
        TICKET_CHANGED,
        NOTIFICATION
    }

    public record RealtimeEvent(Type type, UUID ticketId) {
    }

    private record Outgoing(String topic, RealtimeEvent event) {
    }

    public void ticketChanged(String topic, UUID ticketId) {
        events.publishEvent(new Outgoing(topic, new RealtimeEvent(Type.TICKET_CHANGED, ticketId)));
    }

    public void notificationAdded(UUID userId, UUID ticketId) {
        events.publishEvent(new Outgoing(Topics.user(userId), new RealtimeEvent(Type.NOTIFICATION, ticketId)));
    }

    /** Runs after the commit, so the browser never loads data that isn't saved yet. */
    @TransactionalEventListener
    void send(Outgoing outgoing) {
        messaging.convertAndSend(outgoing.topic(), outgoing.event());
    }
}
