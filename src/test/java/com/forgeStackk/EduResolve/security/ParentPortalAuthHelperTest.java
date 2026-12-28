package com.forgeStackk.EduResolve.security;

import com.forgeStackk.EduResolve.entity.teacher.Parent;
import com.forgeStackk.EduResolve.repository.teacher.ParentRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ParentPortalAuthHelperTest {

    private static final Long USER_ID = 82L;
    private static final UUID PARENT_ID = UUID.randomUUID();

    @Mock ParentRepository parentRepository;
    @InjectMocks ParentPortalAuthHelper helper;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void resolvesParentAndParentIdForAuthenticatedAccount() {
        authenticateAsUser();
        Parent parent = new Parent();
        parent.setParentId(PARENT_ID);
        when(parentRepository.findByUserId(USER_ID)).thenReturn(Optional.of(parent));

        assertThat(helper.resolveParent()).isSameAs(parent);
        assertThat(helper.resolveParentId()).isEqualTo(PARENT_ID);
        verify(parentRepository, org.mockito.Mockito.times(2)).findByUserId(USER_ID);
    }

    @Test
    void rejectsUnauthenticatedCaller() {
        SecurityContextHolder.clearContext();

        assertThatThrownBy(helper::resolveParentId)
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void rejectsAccountWithoutParentProfile() {
        authenticateAsUser();
        when(parentRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(helper::resolveParent)
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode())
                        .isEqualTo(HttpStatus.FORBIDDEN));
    }

    private void authenticateAsUser() {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(USER_ID, null, List.of()));
    }
}
