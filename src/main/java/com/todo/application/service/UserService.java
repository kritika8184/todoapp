package com.todo.application.service;

import com.todo.application.domain.Role;
import com.todo.application.domain.User;
import com.todo.application.repository.UserRepository;
import com.todo.application.security.SecurityUtils;
import com.todo.application.security.UserPrincipal;
import com.todo.application.web.ApiException;
import com.todo.application.web.ErrorCode;
import com.todo.application.web.dto.CreateUserRequest;
import com.todo.application.web.dto.UpdateUserRequest;
import com.todo.application.web.dto.UserResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        UserPrincipal principal = SecurityUtils.currentUser();
        if (userRepository.existsByEmail(request.email().toLowerCase())) {
            throw new ApiException(409, ErrorCode.CONFLICT, "Email already exists");
        }
        User user = new User();
        user.setOrganizationId(principal.getOrganizationId());
        user.setEmail(request.email().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        return UserResponse.from(userRepository.save(user));
    }

    public List<UserResponse> list() {
        UUID orgId = SecurityUtils.currentUser().getOrganizationId();
        return userRepository.findByOrganizationId(orgId).stream().map(UserResponse::from).toList();
    }

    public UserResponse get(UUID id) {
        return UserResponse.from(findInOrg(id));
    }

    @Transactional
    public UserResponse update(UUID id, UpdateUserRequest request) {
        User user = findInOrg(id);
        if (request.role() != null) {
            if (user.getRole() == Role.ADMIN && request.role() != Role.ADMIN) {
                long adminCount = userRepository.countByOrganizationIdAndRole(
                        user.getOrganizationId(), Role.ADMIN);
                if (adminCount <= 1) {
                    throw new ApiException(409, ErrorCode.CONFLICT, "Cannot demote the last admin");
                }
            }
            user.setRole(request.role());
        }
        if (request.password() != null) {
            user.setPasswordHash(passwordEncoder.encode(request.password()));
        }
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public void delete(UUID id) {
        User user = findInOrg(id);
        UserPrincipal principal = SecurityUtils.currentUser();
        if (user.getId().equals(principal.getId())) {
            throw new ApiException(409, ErrorCode.CONFLICT, "Cannot delete your own account");
        }
        if (user.getRole() == Role.ADMIN) {
            long adminCount = userRepository.countByOrganizationIdAndRole(
                    user.getOrganizationId(), Role.ADMIN);
            if (adminCount <= 1) {
                throw new ApiException(409, ErrorCode.CONFLICT, "Cannot delete the last admin");
            }
        }
        userRepository.delete(user);
    }

    private User findInOrg(UUID id) {
        UserPrincipal principal = SecurityUtils.currentUser();
        return userRepository.findById(id)
                .filter(u -> u.getOrganizationId().equals(principal.getOrganizationId()))
                .orElseThrow(() -> new ApiException(404, ErrorCode.NOT_FOUND, "User not found"));
    }
}
