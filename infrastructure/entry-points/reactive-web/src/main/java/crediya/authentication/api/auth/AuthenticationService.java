package crediya.authentication.api.auth;

import crediya.authentication.api.auth.dto.AuthenticationRequest;
import crediya.authentication.api.auth.dto.AuthenticationResponse;
import crediya.authentication.model.exception.BusinessRuleViolationException;
import crediya.authentication.model.user.gateways.UserRepository;
import crediya.authentication.model.auth.gateways.PasswordEncoder;
import crediya.authentication.model.role.RoleType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthenticationService {
    
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;

    public Mono<AuthenticationResponse> authenticate(AuthenticationRequest request) {
        log.info("Authentication attempt for email: {}", request.getEmail());
        
        return userRepository.findByEmail(request.getEmail())
                .switchIfEmpty(Mono.error(new BusinessRuleViolationException("Invalid email or password")))
                .filter(user -> {
                    if (user.getPasswordHash() == null) {
                        log.warn("User {} has no password hash", user.getEmail());
                        return false;
                    }
                    log.info("Password verification - Input: '{}', Hash: '{}'", request.getPassword(), user.getPasswordHash());
                    boolean matches = passwordEncoder.matches(request.getPassword(), user.getPasswordHash());
                    log.info("Password verification for user {}: {}", user.getEmail(), matches ? "SUCCESS" : "FAILED");
                    return matches;
                })
                .switchIfEmpty(Mono.error(new BusinessRuleViolationException("Invalid email or password")))
                .map(user -> {
                    // Check if user has a valid role ID
                    if (user.getRoleId() == null) {
                        log.error("User {} has null roleId - user data is incomplete", user.getEmail());
                        throw new BusinessRuleViolationException("User role is not properly configured. Please contact support.");
                    }

                    // Get role name from role ID using domain logic
                    RoleType roleType = RoleType.fromId(user.getRoleId().toString());
                    String roleName = roleType.getName();

                    log.info("User {} authenticated successfully with role: {}", user.getEmail(), roleName);

                    // Generate JWT token with permissions
                    String token = jwtTokenService.generateToken(user.getId(), roleName);

                    return AuthenticationResponse.builder()
                            .token(token)
                            .tokenType("Bearer")
                            .expiresIn(86400L) // 24 hours
                            .build();
                })
                .doOnError(error -> log.error("Authentication failed for email: {} - {}", 
                        request.getEmail(), error.getMessage()));
    }
}