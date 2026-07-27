package com.kb.tradeon.service;

import com.kb.tradeon.domain.AppUser;
import com.kb.tradeon.domain.AuthSession;
import com.kb.tradeon.domain.UserRole;
import com.kb.tradeon.dto.AuthRequest;
import com.kb.tradeon.dto.RegisterRequest;
import com.kb.tradeon.repository.AppUserRepository;
import com.kb.tradeon.repository.AuthSessionRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceTest {

    private final AppUserRepository appUserRepository = mock(AppUserRepository.class);
    private final AuthSessionRepository authSessionRepository = mock(AuthSessionRepository.class);
    private final PasswordHashService passwordHashService = mock(PasswordHashService.class);
    private final AuthService authService = new AuthService(appUserRepository, authSessionRepository, passwordHashService);

    @Test
    void registersNewUserWithNormalizedUsernameAndSession() {
        AppUser user = new AppUser("newuser", "New User", "hashed", UserRole.USER);
        AuthSession session = new AuthSession("token-1", user);
        when(appUserRepository.existsByUsername("newuser")).thenReturn(false);
        when(passwordHashService.hash("pass1234")).thenReturn("hashed");
        when(appUserRepository.save(any(AppUser.class))).thenReturn(user);
        when(authSessionRepository.save(any(AuthSession.class))).thenReturn(session);

        var response = authService.register(new RegisterRequest(" NewUser ", "pass1234", " New User "));

        assertThat(response.token()).isEqualTo("token-1");
        assertThat(response.username()).isEqualTo("newuser");
        assertThat(response.displayName()).isEqualTo("New User");
    }

    @Test
    void rejectsDuplicateUsername() {
        when(appUserRepository.existsByUsername("testuser")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("testuser", "pass1234", "Test User")))
                .isInstanceOf(DuplicateUsernameException.class);
    }

    @Test
    void logsInWithValidPassword() {
        AppUser user = new AppUser("testuser", "Test User", "hashed", UserRole.USER);
        AuthSession session = new AuthSession("token-2", user);
        when(appUserRepository.findByUsername("testuser")).thenReturn(Optional.of(user));
        when(passwordHashService.matches("test1234", "hashed")).thenReturn(true);
        when(authSessionRepository.save(any(AuthSession.class))).thenReturn(session);

        var response = authService.login(new AuthRequest("TestUser", "test1234"));

        assertThat(response.token()).isEqualTo("token-2");
        assertThat(response.username()).isEqualTo("testuser");
    }

    @Test
    void rejectsInvalidPassword() {
        AppUser user = new AppUser("testuser", "Test User", "hashed", UserRole.USER);
        when(appUserRepository.findByUsername("testuser")).thenReturn(Optional.of(user));
        when(passwordHashService.matches("wrong", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(new AuthRequest("testuser", "wrong")))
                .isInstanceOf(AuthenticationRequiredException.class);
    }

    @Test
    void requiresBearerTokenForCurrentUser() {
        assertThatThrownBy(() -> authService.requireUser(null))
                .isInstanceOf(AuthenticationRequiredException.class);
    }

    @Test
    void returnsUserForValidBearerToken() {
        AppUser user = new AppUser("testuser", "Test User", "hashed", UserRole.USER);
        when(authSessionRepository.findByToken("token-3")).thenReturn(Optional.of(new AuthSession("token-3", user)));

        AppUser result = authService.requireUser("Bearer token-3");

        assertThat(result).isSameAs(user);
        verify(authSessionRepository).findByToken("token-3");
    }

    @Test
    void returnsAdminForValidAdminToken() {
        AppUser admin = new AppUser("admin", "Admin", "hashed", UserRole.ADMIN);
        when(authSessionRepository.findByToken("admin-token")).thenReturn(Optional.of(new AuthSession("admin-token", admin)));

        AppUser result = authService.requireAdmin("Bearer admin-token");

        assertThat(result).isSameAs(admin);
    }

    @Test
    void rejectsUserTokenForAdminOnlyAction() {
        AppUser user = new AppUser("testuser", "Test User", "hashed", UserRole.USER);
        when(authSessionRepository.findByToken("user-token")).thenReturn(Optional.of(new AuthSession("user-token", user)));

        assertThatThrownBy(() -> authService.requireAdmin("Bearer user-token"))
                .isInstanceOf(AuthorizationDeniedException.class);
    }
}
