package com.forgeStackk.EduResolve.ai.service;

import com.forgeStackk.EduResolve.ai.entity.AiConversation;
import com.forgeStackk.EduResolve.ai.entity.AiConversationMessage;
import com.forgeStackk.EduResolve.ai.repository.AiConversationMessageRepository;
import com.forgeStackk.EduResolve.ai.repository.AiConversationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConversationServiceTest {

    @Mock AiConversationRepository conversationRepository;
    @Mock AiConversationMessageRepository messageRepository;
    @InjectMocks ConversationService service;

    @Test
    void getOrCreateReturnsExistingConversationWithoutSaving() {
        AiConversation existing = new AiConversation();
        when(conversationRepository.findBySessionId("session-1")).thenReturn(Optional.of(existing));

        assertThat(service.getOrCreate("session-1", 5L, "8", "Science")).isSameAs(existing);
        verify(conversationRepository, never()).save(any());
    }

    @Test
    void getOrCreateGeneratesSessionIdWhenInputIsBlank() {
        when(conversationRepository.findBySessionId(org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(Optional.empty());
        when(conversationRepository.save(any(AiConversation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AiConversation created = service.getOrCreate("  ", 5L, "8", "Science");

        assertThat(created.getSessionId()).isNotBlank();
        assertThat(created.getUserId()).isEqualTo(5L);
        assertThat(created.getGrade()).isEqualTo("8");
        assertThat(created.getSubject()).isEqualTo("Science");
        verify(conversationRepository).save(created);
    }

    @Test
    void buildContextPlacesSystemPromptFirstAndPreservesHistoryOrder() {
        AiConversationMessage first = message("user", "Question");
        AiConversationMessage second = message("assistant", "Answer");
        when(messageRepository.findByConversationIdOrderByCreatedAtAsc(9L))
                .thenReturn(List.of(first, second));

        List<Map<String, String>> context = service.buildContext(9L, "Be helpful");

        assertThat(context).containsExactly(
                Map.of("role", "system", "content", "Be helpful"),
                Map.of("role", "user", "content", "Question"),
                Map.of("role", "assistant", "content", "Answer"));
    }

    @Test
    void buildContextStopsAtNewestMessageThatExceedsRemainingTokenBudget() {
        AiConversationMessage older = message("user", "Older");
        AiConversationMessage tooLarge = message("assistant", "x".repeat(24_000));
        when(messageRepository.findByConversationIdOrderByCreatedAtAsc(9L))
                .thenReturn(List.of(older, tooLarge));

        List<Map<String, String>> context = service.buildContext(9L, "System");

        assertThat(context).containsExactly(Map.of("role", "system", "content", "System"));
    }

    @Test
    void saveExchangePersistsBothMessagesAndUpdatesConversationCounters() {
        AiConversation conversation = new AiConversation();
        conversation.setMessageCount(3);
        conversation.setTotalTokens(10);
        when(conversationRepository.findById(9L)).thenReturn(Optional.of(conversation));

        service.saveExchange(9L, "hello", "goodbye");

        ArgumentCaptor<AiConversationMessage> captor = ArgumentCaptor.forClass(AiConversationMessage.class);
        verify(messageRepository, org.mockito.Mockito.times(2)).save(captor.capture());
        assertThat(captor.getAllValues()).extracting(AiConversationMessage::getRole)
                .containsExactly("user", "assistant");
        assertThat(captor.getAllValues()).extracting(AiConversationMessage::getTokenCount)
                .containsExactly(1, 1);
        assertThat(conversation.getMessageCount()).isEqualTo(5);
        assertThat(conversation.getTotalTokens()).isEqualTo(12);
        verify(conversationRepository).save(conversation);
    }

    @Test
    void saveExchangeStillPersistsMessagesWhenConversationWasDeleted() {
        when(conversationRepository.findById(9L)).thenReturn(Optional.empty());

        service.saveExchange(9L, "hello", "reply");

        verify(messageRepository, org.mockito.Mockito.times(2)).save(any(AiConversationMessage.class));
        verify(conversationRepository, never()).save(any(AiConversation.class));
    }

    private AiConversationMessage message(String role, String content) {
        AiConversationMessage message = new AiConversationMessage();
        message.setRole(role);
        message.setContent(content);
        return message;
    }
}
