package com.riskhan.desk_pilot_b.common.realtime;

import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import com.riskhan.desk_pilot_b.user.entity.Role;
import java.util.UUID;

/** The WebSocket topics and who may listen to them. */
public final class Topics {

    private Topics() {
    }

    /** Changes to any ticket of a company, for its staff. */
    public static String staff(UUID tenantId) {
        return "/topic/tenants/" + tenantId + "/staff";
    }

    /** One user's notifications and, for customers, changes to their tickets. */
    public static String user(UUID userId) {
        return "/topic/users/" + userId;
    }

    public static boolean canSubscribe(CurrentUser user, String topic) {
        return user(user.id()).equals(topic)
                || (user.role() != Role.CUSTOMER && staff(user.tenantId()).equals(topic));
    }
}
