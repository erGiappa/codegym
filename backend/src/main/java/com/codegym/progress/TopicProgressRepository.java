package com.codegym.progress;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface TopicProgressRepository extends JpaRepository<TopicProgress, Long> {

    /** Argomenti con attività (qualunque stato diverso da NOT_STARTED), dal più recente. */
    List<TopicProgress> findTop5ByStatusNotOrderByUpdatedAtDesc(TopicStatus status);
}
