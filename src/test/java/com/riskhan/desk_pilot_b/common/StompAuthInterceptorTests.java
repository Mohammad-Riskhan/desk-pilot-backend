package com.riskhan.desk_pilot_b.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.riskhan.desk_pilot_b.ApiTestSupport;
import com.riskhan.desk_pilot_b.common.realtime.Topics;
import com.riskhan.desk_pilot_b.common.security.JwtService;
import com.riskhan.desk_pilot_b.common.security.StompAuthInterceptor;
import java.security.Principal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.access.AccessDeniedException;

class StompAuthInterceptorTests extends ApiTestSupport {

    @Autowired
    private StompAuthInterceptor interceptor;

    @Autowired
    private JwtService jwtService;

    @Test
    void usersSubscribeOnlyToTheirOwnTopics() throws Exception {
        Company company = newCompany();
        String customer = newCustomerToken(company, "customer@test.lk");
        JwtService.Subject admin = jwtService.parse(company.adminToken());
        JwtService.Subject otherAdmin = jwtService.parse(newCompany().adminToken());
        Principal adminUser = connect(company.adminToken());
        Principal customerUser = connect(customer);

        subscribe(adminUser, Topics.staff(admin.tenantId()));
        subscribe(adminUser, Topics.user(admin.userId()));
        subscribe(customerUser, Topics.user(jwtService.parse(customer).userId()));

        assertDenied(adminUser, Topics.staff(otherAdmin.tenantId()));
        assertDenied(adminUser, Topics.user(otherAdmin.userId()));
        assertDenied(customerUser, Topics.staff(admin.tenantId()));
        assertDenied(customerUser, Topics.user(admin.userId()));
        for (String topic : new String[] {"/topic/**", "/topic/tenants/*/staff", "", null}) {
            assertDenied(adminUser, topic);
        }
        assertDenied(null, Topics.staff(admin.tenantId()));
    }

    @Test
    void connectingNeedsAValidTokenAndSendingIsNotPossible() throws Exception {
        assertThatThrownBy(() -> connect("wrong")).isInstanceOf(AccessDeniedException.class);
        Principal user = connect(newCompany().adminToken());
        assertThat(user).isNotNull();
        assertThatThrownBy(() -> send(StompCommand.SEND, user, "/topic/users/x", null))
                .isInstanceOf(AccessDeniedException.class);
    }

    private Principal connect(String token) {
        return send(StompCommand.CONNECT, null, null, token).getUser();
    }

    private void subscribe(Principal user, String topic) {
        send(StompCommand.SUBSCRIBE, user, topic, null);
    }

    private void assertDenied(Principal user, String topic) {
        assertThatThrownBy(() -> subscribe(user, topic)).isInstanceOf(AccessDeniedException.class);
    }

    private StompHeaderAccessor send(StompCommand command, Principal user, String destination, String token) {
        StompHeaderAccessor frame = StompHeaderAccessor.create(command);
        frame.setLeaveMutable(true);
        frame.setUser(user);
        frame.setDestination(destination);
        if (token != null) {
            frame.setNativeHeader("Authorization", "Bearer " + token);
        }
        interceptor.preSend(MessageBuilder.createMessage(new byte[0], frame.getMessageHeaders()), null);
        return frame;
    }
}
