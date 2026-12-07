package com.flowsuite.flowsuite.service;

import com.flowsuite.flowsuite.dto.LoginRequest;
import com.flowsuite.flowsuite.dto.SignupRequest;
import com.flowsuite.flowsuite.dto.SignupResponse;
import com.flowsuite.flowsuite.dto.TokenResponse;
import com.flowsuite.flowsuite.model.Membership;
import com.flowsuite.flowsuite.model.RefreshToken;
import com.flowsuite.flowsuite.model.Role;
import com.flowsuite.flowsuite.model.User;
import com.flowsuite.flowsuite.model.Workspace;
import com.flowsuite.flowsuite.repository.MembershipRepository;
import com.flowsuite.flowsuite.repository.RefreshTokenRepository;
import com.flowsuite.flowsuite.repository.UserRepository;
import com.flowsuite.flowsuite.repository.WorkspaceRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final WorkspaceRepository workspaceRepository;
    private final MembershipRepository membershipRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final SubscriptionService subscriptionService;
    private final long refreshTokenDays;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(UserRepository userRepository,
                       WorkspaceRepository workspaceRepository,
                       MembershipRepository membershipRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       SubscriptionService subscriptionService,
                       @Value("${app.jwt.refresh-token-days}") long refreshTokenDays) {
        this.userRepository = userRepository;
        this.workspaceRepository = workspaceRepository;
        this.membershipRepository = membershipRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.subscriptionService = subscriptionService;
        this.refreshTokenDays = refreshTokenDays;
    }

    @Transactional
    public SignupResponse signup(SignupRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        }

        User user = userRepository.save(
                new User(email, passwordEncoder.encode(request.password()), request.fullName().trim()));
        Workspace workspace = workspaceRepository.save(new Workspace(request.companyName().trim()));
        membershipRepository.save(new Membership(user, workspace, Role.OWNER));
        subscriptionService.createFreeSubscription(workspace.getId());

        return new SignupResponse(user.getId(), workspace.getId(), user.getEmail(), Role.OWNER.name());
    }

    @Transactional
    public TokenResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        // Same message for an unknown email and a wrong password, so attackers can't tell which emails exist
        User user = userRepository.findByEmail(email)
                .orElseThrow(this::invalidCredentials);

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw invalidCredentials();
        }

        return issueTokens(user);
    }

    // noRollbackFor: when a used token is reused, the revocations must be saved even though we then return an error
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public TokenResponse refresh(String rawRefreshToken) {
        RefreshToken stored = refreshTokenRepository.findByTokenHash(sha256(rawRefreshToken))
                .orElseThrow(this::invalidRefreshToken);

        if (stored.getRevokedAt() != null) {
            // A used token came back, so it may have been copied. Sign the user out everywhere.
            revokeAllFor(stored.getUser().getId());
            throw invalidRefreshToken();
        }

        if (stored.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw invalidRefreshToken();
        }

        stored.revoke();
        return issueTokens(stored.getUser());
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        refreshTokenRepository.findByTokenHash(sha256(rawRefreshToken)).ifPresent(RefreshToken::revoke);
    }

    private TokenResponse issueTokens(User user) {
        String rawRefreshToken = generateRefreshToken();
        refreshTokenRepository.save(new RefreshToken(
                user,
                sha256(rawRefreshToken),
                LocalDateTime.now().plusDays(refreshTokenDays)));

        return new TokenResponse(
                jwtService.createAccessToken(user),
                rawRefreshToken,
                "Bearer",
                jwtService.accessTokenSeconds());
    }

    private void revokeAllFor(Long userId) {
        refreshTokenRepository.findByUserIdAndRevokedAtIsNull(userId).forEach(RefreshToken::revoke);
    }

    private String generateRefreshToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256(String value) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    private ResponseStatusException invalidCredentials() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
    }

    private ResponseStatusException invalidRefreshToken() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token is invalid or expired");
    }
}