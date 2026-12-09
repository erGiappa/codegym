package com.codegym.coach;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CoachConversationRepository extends JpaRepository<CoachConversation, Long> {
    Optional<CoachConversation> findByTopicId(Long topicId);
}
