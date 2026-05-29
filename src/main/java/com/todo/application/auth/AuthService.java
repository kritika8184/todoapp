package com.todo.application.auth;

import com.todo.application.auth.dto.LoginRequest;
import com.todo.application.auth.dto.RegisterRequest;
import com.todo.application.auth.dto.TokenResponse;
import com.todo.application.domain.Organization;
import com.todo.application.domain.RefreshToken;
import com.todo.application.domain.Role;
import com.todo.application.domain.User;
import com.todo.application.repository.OrganizationRepository;
import com.todo.application.repository.UserRepository;
import com.todo.application.security.UserPrincipal;
import com.todo.application.web.ApiException;
import com.todo.application.web.ErrorCode;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final AuthenticationManager authenticationManager;

    public AuthService(
            OrganizationRepository organizationRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RefreshTokenService refreshTokenService,
            AuthenticationManager authenticationManager) {
        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.authenticationManager = authenticationManager;
    }

    @Transactional
    public TokenResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new ApiException(409, ErrorCode.CONFLICT, "Email already registered");
        }

        Organization org = new Organization();
        org.setName(request.organizationName());
        organizationRepository.save(org);

        User user = new User();
        user.setOrganizationId(org.getId());
        user.setEmail(request.email().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.ADMIN);
        userRepository.save(user);

        return issueTokens(new UserPrincipal(user));
    }

    public TokenResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().toLowerCase(), request.password()));
        User user = userRepository.findByEmail(request.email().toLowerCase())
                .orElseThrow(() -> new ApiException(401, ErrorCode.INVALID_CREDENTIALS, "Invalid credentials"));
        return issueTokens(new UserPrincipal(user));
    }

    @Transactional
    public TokenResponse refresh(String rawRefreshToken) {
        RefreshToken existing = refreshTokenService.validateAndGet(rawRefreshToken);
        User user = userRepository.findById(existing.getUserId())
                .orElseThrow(() -> new ApiException(401, ErrorCode.UNAUTHORIZED, "User not found"));

        RefreshTokenService.CreatedRefreshToken created = refreshTokenService.createAndPersist(user);
        refreshTokenService.revoke(existing, created.entity().getId());

        return issueTokens(new UserPrincipal(user), created.rawToken());
    }

    private TokenResponse issueTokens(UserPrincipal principal) {
        User user = userRepository.findById(principal.getId()).orElseThrow();
        RefreshTokenService.CreatedRefreshToken created = refreshTokenService.createAndPersist(user);
        return issueTokens(principal, created.rawToken());
    }

    private TokenResponse issueTokens(UserPrincipal principal, String refreshToken) {
        return new TokenResponse(
                jwtService.generateAccessToken(principal),
                refreshToken,
                jwtService.accessExpirationSeconds());
    }
}
