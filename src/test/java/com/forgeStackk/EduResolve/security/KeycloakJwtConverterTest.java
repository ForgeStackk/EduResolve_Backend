package com.forgeStackk.EduResolve.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class KeycloakJwtConverterTest {

    private final KeycloakJwtConverter converter = new KeycloakJwtConverter();

    @Test
    void convertMapsApplicationRolesAndFiltersKeycloakInternalRoles() {
        Jwt jwt = jwt(Map.of("realm_access", Map.of("roles", List.of("student", "teacher",
            "default-roles-eduresolve", "offline_access", "uma_authorization"))),
            "preferred_username", "sana");

        JwtAuthenticationToken authentication = (JwtAuthenticationToken) converter.convert(jwt);

        assertThat(authentication.getName()).isEqualTo("sana");
        assertThat(authentication.getAuthorities())
                .extracting("authority")
                .containsExactlyInAnyOrder("ROLE_STUDENT", "ROLE_TEACHER");
    }

    @Test
    void convertUsesSubjectWhenPreferredUsernameIsAbsent() {
        Jwt jwt = jwt(Map.of("realm_access", Map.of("roles", List.of("admin"))), "sub", "user-123");

        JwtAuthenticationToken authentication = (JwtAuthenticationToken) converter.convert(jwt);

        assertThat(authentication.getName()).isEqualTo("user-123");
        assertThat(authentication.getAuthorities()).extracting("authority").containsExactly("ROLE_ADMIN");
    }

    @Test
    void convertReturnsNoAuthoritiesWhenRealmAccessIsMissing() {
        Jwt jwt = jwt(Map.of(), "sub", "user-456");

        JwtAuthenticationToken authentication = (JwtAuthenticationToken) converter.convert(jwt);

        assertThat(authentication.getAuthorities()).isEmpty();
    }

    private Jwt jwt(Map<String, Object> claims, String nameClaim, String nameValue) {
        return Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject("fallback-subject")
                .claim(nameClaim, nameValue)
                .claims(allClaims -> allClaims.putAll(claims))
                .build();
    }
}
