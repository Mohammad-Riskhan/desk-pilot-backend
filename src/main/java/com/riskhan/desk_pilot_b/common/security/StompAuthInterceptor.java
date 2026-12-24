package com.riskhan.desk_pilot_b.common.security;

import com.riskhan.desk_pilot_b.common.realtime.Topics;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Checks what browsers send over the WebSocket: a valid JWT to connect, and only their own topics to subscribe to.
 * Browsers never send messages here; changes go through the REST API.
 */
@Component
@RequiredArgsConstructor
public class StompAuthInterceptor implements ChannelInterceptor {

    private final TokenAuthenticator authenticator;

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor frame = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (frame == null || frame.getCommand() == null) {
            return message; // a heartbeat
        }
        StompCommand command = frame.getCommand();
        switch (command) {
            case CONNECT, STOMP -> frame.setUser(authenticator
                    .authenticate(frame.getFirstNativeHeader(HttpHeaders.AUTHORIZATION))
                    .orElseThrow(() -> new AccessDeniedException("Please log in")));
            case SUBSCRIBE -> {
                if (!Topics.canSubscribe(currentUser(frame.getUser()), frame.getDestination())) {
                    throw new AccessDeniedException("Not allowed to subscribe to this topic");
                }
            }
            case UNSUBSCRIBE, DISCONNECT -> { }
            default -> throw new AccessDeniedException(command + " is not supported");
        }
        return message;
    }

    private static CurrentUser currentUser(Principal principal) {
        if (principal instanceof Authentication authentication
                && authentication.getPrincipal() instanceof CurrentUser user) {
            return user;
        }
        throw new AccessDeniedException("Please log in");
    }
}
