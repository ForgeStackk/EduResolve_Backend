package com.forgeStackk.EduResolve.security;

import com.forgeStackk.EduResolve.entity.UserLogin;
import com.forgeStackk.EduResolve.repository.UserLoginRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminAuthHelperTest {

    @Mock UserLoginRepository userLoginRepository;
    @InjectMocks AdminAuthHelper helper;

    @Test
    void resolveRejectsNonJwtPrincipal() {
        assertThatThrownBy(() -> helper.resolve(() -> "not-a-jwt"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void resolveRejectsMissingEmailClaim() {
        assertThatThrownBy(() -> helper.resolve(jwtPrincipal(null)))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getReason())
                        .contains("Email claim missing"));
    }

    @Test
    void resolvesAdminAndConvenienceFieldsFromEmailClaim() {
        UserLogin user = new UserLogin();
        user.setId(42L);
        user.setEmail("admin@example.test");
        user.setFirstName("Asha");
        user.setLastName("Rao");
        user.setSchoolName("North School");
        when(userLoginRepository.findByEmail("admin@example.test")).thenReturn(Optional.of(user));
        Principal principal = jwtPrincipal("admin@example.test");

        assertThat(helper.resolve(principal)).isSameAs(user);
        assertThat(helper.resolveUserId(principal)).isEqualTo(42L);
        assertThat(helper.resolveAdminName(principal)).isEqualTo("Asha Rao");
        assertThat(helper.resolveSchoolName(principal)).isEqualTo("North School");
        verify(userLoginRepository, org.mockito.Mockito.times(4)).findByEmail("admin@example.test");
    }

    @Test
    void resolveRejectsUnknownAdmin() {
        when(userLoginRepository.findByEmail("missing@example.test")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> helper.resolve(jwtPrincipal("missing@example.test")))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    private Principal jwtPrincipal(String email) {
        Jwt.Builder builder = Jwt.withTokenValue("test-token").header("alg", "none").subject("admin");
        if (email != null) builder.claim("email", email);
        return new JwtAuthenticationToken(builder.build());
    }
}
