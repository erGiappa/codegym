package com.codegym.feynman;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.codegym.catalog.CatalogDtos.Crumb;
import com.codegym.catalog.CatalogService;
import com.codegym.catalog.NotFoundException;
import com.codegym.catalog.LessonRepository;
import com.codegym.progress.ProgressService;

import org.springframework.transaction.support.TransactionTemplate;

class FeynmanServiceResetTest {

    private FeynmanSessionRepository sessions;
    private FeynmanAttemptRepository attempts;
    private CatalogService catalog;
    private ProgressService progress;
    private FeynmanService service;

    @BeforeEach
    void setUp() {
        sessions = mock(FeynmanSessionRepository.class);
        attempts = mock(FeynmanAttemptRepository.class);
        catalog = mock(CatalogService.class);
        progress = mock(ProgressService.class);
        service = new FeynmanService(sessions, attempts, mock(LessonRepository.class), catalog,
                mock(FeynmanEvaluator.class), progress, mock(TransactionTemplate.class));
    }

    @Test
    void resetDeletesAllTopicHistoryRefreshesProgressAndOpensAnEmptySession() {
        when(catalog.topicPath(12L)).thenReturn(List.of(new Crumb("topic", 12L, "Argomento")));
        when(sessions.save(any(FeynmanSession.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(attempts.findBySessionIdOrderBySortOrderAsc(any())).thenReturn(List.of());

        FeynmanDtos.SessionResponse response = service.resetTopic(12L);

        verify(attempts).deleteByTopicId(12L);
        verify(sessions).deleteByTopicId(12L);
        verify(progress).refresh(12L);
        assertThat(response.topicId()).isEqualTo(12L);
        assertThat(response.status()).isEqualTo(FeynmanStatus.ACTIVE);
        assertThat(response.attempts()).isEmpty();
    }

    @Test
    void resetOfUnknownTopicFailsWithoutDeletingItsHistory() {
        when(catalog.topicPath(12L)).thenThrow(new NotFoundException("Argomento", 12L));

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.resetTopic(12L))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(attempts, sessions, progress);
    }
}
