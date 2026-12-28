package com.forgeStackk.EduResolve.security;

import com.forgeStackk.EduResolve.entity.UserLogin;
import com.forgeStackk.EduResolve.entity.teacher.Teacher;
import com.forgeStackk.EduResolve.enums.TeacherStatus;
import com.forgeStackk.EduResolve.repository.UserLoginRepository;
import com.forgeStackk.EduResolve.repository.teacher.TeacherRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TeacherPortalAuthHelperTest {

    private static final Long USER_ID = 73L;

    @Mock TeacherRepository teacherRepository;
    @Mock UserLoginRepository userLoginRepository;
    @InjectMocks TeacherPortalAuthHelper helper;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void returnsExistingTeacherIdWithoutCreatingAnotherTeacher() {
        authenticateAsUser();
        UUID teacherId = UUID.randomUUID();
        Teacher teacher = new Teacher();
        teacher.setTeacherId(teacherId);
        when(teacherRepository.findByUserId(USER_ID)).thenReturn(Optional.of(teacher));

        assertThat(helper.resolveTeacherId()).isEqualTo(teacherId);
        verify(teacherRepository, org.mockito.Mockito.never()).save(any());
    }

    @Test
    void bootstrapsTeacherFromLinkedUserWhenNoTeacherExists() {
        authenticateAsUser();
        when(teacherRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());
        UserLogin user = new UserLogin();
        user.setFirstName("Mira");
        user.setLastName("Sen");
        user.setEmail("mira@example.test");
        user.setPhoneNumber("555-0101");
        when(userLoginRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        UUID teacherId = UUID.randomUUID();
        when(teacherRepository.save(any(Teacher.class))).thenAnswer(invocation -> {
            Teacher saved = invocation.getArgument(0);
            saved.setTeacherId(teacherId);
            return saved;
        });

        assertThat(helper.resolveTeacherId()).isEqualTo(teacherId);
        ArgumentCaptor<Teacher> captor = ArgumentCaptor.forClass(Teacher.class);
        verify(teacherRepository).save(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(USER_ID);
        assertThat(captor.getValue().getFullName()).isEqualTo("Mira Sen");
        assertThat(captor.getValue().getEmail()).isEqualTo("mira@example.test");
        assertThat(captor.getValue().getPhone()).isEqualTo("555-0101");
        assertThat(captor.getValue().getStatus()).isEqualTo(TeacherStatus.ACTIVE);
    }

    @Test
    void usesEmailWhenBootstrappedUserHasNoName() {
        authenticateAsUser();
        when(teacherRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());
        UserLogin user = new UserLogin();
        user.setEmail("teacher@example.test");
        when(userLoginRepository.findById(USER_ID)).thenReturn(Optional.of(user));
        when(teacherRepository.save(any(Teacher.class))).thenAnswer(invocation -> invocation.getArgument(0));

        helper.resolveTeacherId();

        ArgumentCaptor<Teacher> captor = ArgumentCaptor.forClass(Teacher.class);
        verify(teacherRepository).save(captor.capture());
        assertThat(captor.getValue().getFullName()).isEqualTo("teacher@example.test");
    }

    @Test
    void rejectsCallerWithoutAuthentication() {
        SecurityContextHolder.clearContext();

        assertThatThrownBy(helper::resolveTeacherId)
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void rejectsBootstrapWhenLinkedUserIsMissing() {
        authenticateAsUser();
        when(teacherRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());
        when(userLoginRepository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(helper::resolveTeacherId)
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode())
                        .isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void resolvesUserLoginIdAndSchoolName() {
        authenticateAsUser();
        UserLogin user = new UserLogin();
        user.setSchoolName("West School");
        when(userLoginRepository.findById(USER_ID)).thenReturn(Optional.of(user));

        assertThat(helper.resolveUserLoginId()).isEqualTo(USER_ID);
        assertThat(helper.resolveSchoolName()).isEqualTo("West School");
    }

    private void authenticateAsUser() {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(USER_ID, null, List.of()));
    }
}
