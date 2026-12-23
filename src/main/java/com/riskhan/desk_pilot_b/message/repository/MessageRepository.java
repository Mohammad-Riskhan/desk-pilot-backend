package com.riskhan.desk_pilot_b.message.repository;

import com.riskhan.desk_pilot_b.message.entity.Message;
import com.riskhan.desk_pilot_b.message.entity.MessageType;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MessageRepository extends JpaRepository<Message, UUID> {

    @EntityGraph(attributePaths = "author")
    List<Message> findByTicketIdAndTenantIdAndTypeInOrderBySeq(
            UUID ticketId, UUID tenantId, Collection<MessageType> types);
}
