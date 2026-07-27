package com.kb.tradeon.service;

import com.kb.tradeon.domain.AppUser;
import com.kb.tradeon.domain.AuthSession;
import com.kb.tradeon.domain.UserRole;
import com.kb.tradeon.dto.AuthRequest;
import com.kb.tradeon.dto.AuthResponse;
import com.kb.tradeon.dto.RegisterRequest;
import com.kb.tradeon.repository.AppUserRepository;
import com.kb.tradeon.repository.AuthSessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AuthService {

    private final AppUserRepository appUserRepository;
    private final AuthSessionRepository authSessionRepository;
    private final PasswordHashService passwordHashService;

    public AuthService(
            AppUserRepository appUserRepository,
            AuthSessionRepository authSessionRepository,
            PasswordHashService passwordHashService
    ) {
        this.appUserRepository = appUserRepository;
        this.authSessionRepository = authSessionRepository;
        this.passwordHashService = passwordHashService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String username = normalizeUsername(request.username());
        if (appUserRepository.existsByUsername(username)) {
            throw new DuplicateUsernameException("\uC774\uBBF8 \uC0AC\uC6A9 \uC911\uC778 \uC544\uC774\uB514\uC785\uB2C8\uB2E4.");
        }

        AppUser user = appUserRepository.save(new AppUser(
                username,
                request.displayName().trim(),
                passwordHashService.hash(request.password()),
                UserRole.USER
        ));
        return issueSession(user);
    }

    @Transactional
    public AuthResponse login(AuthRequest request) {
        String username = normalizeUsername(request.username());
        AppUser user = appUserRepository.findByUsername(username)
                .orElseThrow(() -> new AuthenticationRequiredException("\uC544\uC774\uB514 \uB610\uB294 \uBE44\uBC00\uBC88\uD638\uAC00 \uC62C\uBC14\uB974\uC9C0 \uC54A\uC2B5\uB2C8\uB2E4."));

        if (!passwordHashService.matches(request.password(), user.getPasswordHash())) {
            throw new AuthenticationRequiredException("\uC544\uC774\uB514 \uB610\uB294 \uBE44\uBC00\uBC88\uD638\uAC00 \uC62C\uBC14\uB974\uC9C0 \uC54A\uC2B5\uB2C8\uB2E4.");
        }

        return issueSession(user);
    }

    @Transactional(readOnly = true)
    public AppUser requireUser(String authorizationHeader) {
        String token = extractBearerToken(authorizationHeader);
        return authSessionRepository.findByToken(token)
                .map(AuthSession::getUser)
                .orElseThrow(() -> new AuthenticationRequiredException("\uB85C\uADF8\uC778\uC774 \uD544\uC694\uD569\uB2C8\uB2E4."));
    }

    @Transactional(readOnly = true)
    public AppUser requireAdmin(String authorizationHeader) {
        AppUser user = requireUser(authorizationHeader);
        if (user.getRole() != UserRole.ADMIN) {
            throw new AuthorizationDeniedException("\uAD00\uB9AC\uC790 \uAD8C\uD55C\uC774 \uD544\uC694\uD569\uB2C8\uB2E4.");
        }
        return user;
    }

    @Transactional
    public void ensureSeedUser(String username, String password, String displayName, UserRole role) {
        String normalizedUsername = normalizeUsername(username);
        if (appUserRepository.existsByUsername(normalizedUsername)) {
            return;
        }
        appUserRepository.save(new AppUser(
                normalizedUsername,
                displayName,
                passwordHashService.hash(password),
                role
        ));
    }

    private AuthResponse issueSession(AppUser user) {
        AuthSession session = authSessionRepository.save(new AuthSession(UUID.randomUUID().toString(), user));
        return new AuthResponse(
                session.getToken(),
                user.getId(),
                user.getUsername(),
                user.getDisplayName(),
                user.getRole().name()
        );
    }

    private String extractBearerToken(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            throw new AuthenticationRequiredException("\uB85C\uADF8\uC778\uC774 \uD544\uC694\uD569\uB2C8\uB2E4.");
        }
        String token = authorizationHeader.substring("Bearer ".length()).trim();
        if (token.isBlank()) {
            throw new AuthenticationRequiredException("\uB85C\uADF8\uC778\uC774 \uD544\uC694\uD569\uB2C8\uB2E4.");
        }
        return token;
    }

    private String normalizeUsername(String username) {
        return username.trim().toLowerCase();
    }
}
