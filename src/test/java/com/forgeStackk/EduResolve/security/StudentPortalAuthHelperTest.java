package com.forgeStackk.EduResolve.security;

import com.forgeStackk.EduResolve.entity.StudentProfile;
import com.forgeStackk.EduResolve.entity.UserLogin;
import com.forgeStackk.EduResolve.entity.teacher.Student;
import com.forgeStackk.EduResolve.repository.StudentProfileRepository;
import com.forgeStackk.EduResolve.repository.UserLoginRepository;
import com.forgeStackk.EduResolve.repository.teacher.StudentRepository;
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
class StudentPortalAuthHelperTest {

    private static final Long USER_ID = 91L;
    private static final UUID STUDENT_ID = UUID.randomUUID();

    @Mock StudentRepository studentRepository;
    @Mock StudentProfileRepository studentProfileRepository;
    @Mock UserLoginRepository userLoginRepository;
    @InjectMocks StudentPortalAuthHelper helper;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void resolvesStudentUuidAndUserLoginIdForAuthenticatedStudent() {
        authenticateAsUser();
        when(studentRepository.findByUserId(USER_ID)).thenReturn(Optional.of(student()));

        assertThat(helper.resolveStudentId()).isEqualTo(STUDENT_ID);
        assertThat(helper.resolveUserLoginId()).isEqualTo(USER_ID);
        verify(studentRepository, org.mockito.Mockito.times(2)).findByUserId(USER_ID);
    }

    @Test
    void resolvesStudentProfileIdAndSchoolName() {
        authenticateAsUser();
        StudentProfile profile = new StudentProfile();
        profile.setId(17L);
        when(studentProfileRepository.findByUserId(USER_ID)).thenReturn(Optional.of(profile));
        UserLogin login = new UserLogin();
        login.setSchoolName("Central School");
        when(userLoginRepository.findById(USER_ID)).thenReturn(Optional.of(login));

        assertThat(helper.resolveStudentProfileId()).isEqualTo(17L);
        assertThat(helper.resolveSchoolName()).isEqualTo("Central School");
    }

    @Test
    void rejectsUnauthenticatedCaller() {
        SecurityContextHolder.clearContext();

        assertThatThrownBy(helper::resolveStudentId)
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void rejectsAuthenticatedCallerWithoutStudentProfile() {
        authenticateAsUser();
        when(studentRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(helper::resolveStudentId)
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode())
                        .isEqualTo(HttpStatus.FORBIDDEN));
    }

    private void authenticateAsUser() {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(USER_ID, null, List.of()));
    }

    private Student student() {
        return new Student(STUDENT_ID, "Student", "1", UUID.randomUUID(), null, null, USER_ID, 1L);
    }
}
