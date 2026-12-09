package com.codegym.coach;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CoachMessageRepository extends JpaRepository<CoachMessage, Long> {
    /** Gli ultimi messaggi, dal più recente: il chiamante li riordina se servono in ordine cronologico. */
    List<CoachMessage> findTop30ByConversationIdOrderByIdDesc(Long conversationId);

    long deleteByConversationId(Long conversationId);
}
