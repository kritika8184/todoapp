package com.todo.application.auth;

import com.todo.application.config.JwtProperties;
import com.todo.application.domain.RefreshToken;
import com.todo.application.domain.User;
import com.todo.application.repository.RefreshTokenRepository;
import com.todo.application.web.ApiException;
import com.todo.application.web.ErrorCode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtProperties jwtProperties;

    public RefreshTokenService(RefreshTokenRepository refreshTokenRepository, JwtProperties jwtProperties) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtProperties = jwtProperties;
    }

    public record CreatedRefreshToken(String rawToken, RefreshToken entity) {
    }

    @Transactional
    public CreatedRefreshToken createAndPersist(User user) {
        String rawToken = UUID.randomUUID() + "." + UUID.randomUUID();
        RefreshToken entity = new RefreshToken();
        entity.setUserId(user.getId());
        entity.setTokenHash(hash(rawToken));
        entity.setExpiresAt(Instant.now().plusSeconds(jwtProperties.refreshExpirationDays() * 24 * 3600));
        refreshTokenRepository.save(entity);
        return new CreatedRefreshToken(rawToken, entity);
    }

    @Transactional
    public RefreshToken validateAndGet(String rawToken) {
        RefreshToken token = refreshTokenRepository.findByTokenHash(hash(rawToken))
                .orElseThrow(() -> new ApiException(401, ErrorCode.UNAUTHORIZED, "Invalid refresh token"));

        if (token.getRevokedAt() != null) {
            refreshTokenRepository.revokeAllActiveForUser(token.getUserId(), Instant.now());
            throw new ApiException(401, ErrorCode.TOKEN_REUSED, "Refresh token reuse detected; all sessions revoked");
        }

        if (!token.isActive()) {
            throw new ApiException(401, ErrorCode.UNAUTHORIZED, "Refresh token expired");
        }

        return token;
    }

    @Transactional
    public void revoke(RefreshToken token, UUID replacedById) {
        token.setRevokedAt(Instant.now());
        token.setReplacedByTokenId(replacedById);
        refreshTokenRepository.save(token);
    }

    public String hash(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
