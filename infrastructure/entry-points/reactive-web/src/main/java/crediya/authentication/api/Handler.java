package crediya.authentication.api;

import crediya.authentication.api.dto.UserCreateRequest;
import crediya.authentication.api.dto.UserResponse;
import crediya.authentication.usecase.user.UserUseCase;
import crediya.authentication.model.user.User;
import crediya.authentication.api.mapper.UserMapper;
import crediya.authentication.api.constants.LogMessages;
import crediya.authentication.api.constants.AuthorizationConstants;
import crediya.authentication.api.util.ErrorResponseUtil;
import crediya.authentication.model.exception.ValidationException;
import crediya.authentication.model.exception.BusinessRuleViolationException;
import crediya.authentication.model.exception.AuthenticationException;
import crediya.authentication.model.exception.AuthorizationException;
import crediya.authentication.model.auth.gateways.PasswordEncoder;
import crediya.authentication.api.config.AuthorizationProperties;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.Jwt;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Validator;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

@Slf4j
@Component
public class Handler {
    private final UserUseCase userUseCase;
    private final Validator validator;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final AuthorizationProperties authorizationProperties;
    private final ReactiveJwtDecoder jwtDecoder;

    public Handler(UserUseCase userUseCase, Validator validator, UserMapper userMapper,
                   PasswordEncoder passwordEncoder, AuthorizationProperties authorizationProperties,
                   ReactiveJwtDecoder jwtDecoder) {
        this.userUseCase = userUseCase;
        this.validator = validator;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.authorizationProperties = authorizationProperties;
        this.jwtDecoder = jwtDecoder;
    }

    public Mono<ServerResponse> listenSaveUser(ServerRequest request) {
        log.info(LogMessages.POST_REQUEST_RECEIVED,
                request.remoteAddress().map(addr -> addr.getAddress().getHostAddress()).orElse("unknown"),
                request.headers().firstHeader("User-Agent"));

        return validateJwtAndCheckPermission(request, AuthorizationConstants.Resources.USER_MANAGEMENT, AuthorizationConstants.Actions.CREATE)
                .flatMap(jwtClaims -> request.bodyToMono(UserCreateRequest.class)
                        .flatMap(this::validateRequest)
                        .flatMap(validRequest -> {
                            try {
                                User user = userMapper.toDomain(validRequest);
                                String hashedPassword = passwordEncoder.encode(validRequest.getPassword());
                                user.setPasswordHash(hashedPassword);
                                return userUseCase.saveUser(user);
                            } catch (Exception e) {
                                return Mono.error(e);
                            }
                        })
                        .flatMap(savedUser -> {
                            log.info(LogMessages.USER_CREATED_SUCCESS, savedUser.getId());
                            UserResponse response = userMapper.toResponse(savedUser);
                            return ServerResponse.status(HttpStatus.CREATED)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .bodyValue(response);
                        }))
                .onErrorResume(this::handleError)
                .doOnError(error -> log.error(LogMessages.POST_REQUEST_ERROR, error.getMessage()));
    }

    public Mono<ServerResponse> listenGetAllUsers(ServerRequest request) {
        log.info("🚀 [GET /users] Handler reached - IP: {}, User-Agent: {}",
                request.remoteAddress().map(addr -> addr.getAddress().getHostAddress()).orElse("unknown"),
                request.headers().firstHeader("User-Agent"));
        log.info(LogMessages.GET_REQUEST_RECEIVED,
                request.remoteAddress().map(addr -> addr.getAddress().getHostAddress()).orElse("unknown"),
                request.headers().firstHeader("User-Agent"));

        return validateJwtAndCheckPermission(request, AuthorizationConstants.Resources.USER_MANAGEMENT, AuthorizationConstants.Actions.VIEW_ALL)
                .flatMap(jwtClaims -> ServerResponse.ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(userUseCase.getAllUsers().map(userMapper::toResponse), UserResponse.class))
                .onErrorResume(this::handleUnauthorized)
                .doOnSuccess(response -> log.info(LogMessages.GET_RESPONSE_SUCCESS))
                .doOnError(error -> log.error(LogMessages.GET_REQUEST_ERROR, error.getMessage()));
    }


    private Mono<UserCreateRequest> validateRequest(UserCreateRequest request) {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(request, "userCreateRequest");
        validator.validate(request, bindingResult);
        
        if (bindingResult.hasErrors()) {
            log.info(LogMessages.VALIDATION_FAILED, bindingResult.getAllErrors());
            StringBuilder errorMessage = new StringBuilder("Validation failed: ");
            bindingResult.getAllErrors().forEach(error -> 
                errorMessage.append(error.getDefaultMessage()).append("; "));
            return Mono.error(new ValidationException(errorMessage.toString()));
        }
        
        return Mono.just(request);
    }

    private Mono<JwtClaims> validateJwtAndCheckPermission(ServerRequest request, String resource, String action) {
        log.info("🔍 Starting JWT validation for resource: {}, action: {}", resource, action);

        String authHeader = request.headers().firstHeader("Authorization");
        log.info("🔑 Authorization header present: {}", authHeader != null);

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            log.warn("❌ Missing or invalid Authorization header");
            return Mono.error(new AuthenticationException("Missing or invalid Authorization header"));
        }

        String token = authHeader.substring(7);
        log.info("🎫 JWT token extracted, length: {} chars", token.length());

        return jwtDecoder.decode(token)
                .map(jwt -> {
                    log.info("✅ JWT decoded successfully");

                    String userId = jwt.getSubject();
                    String role = jwt.getClaimAsString("role");
                    log.info("👤 JWT claims - userId: {}, role: {}", userId, role);

                    if (userId == null || role == null) {
                        log.warn("❌ Missing required claims: userId={}, role={}", userId, role);
                        throw new AuthenticationException("Missing required claims: userId or role");
                    }

                    boolean hasPermission = authorizationProperties.hasPermission(role, resource, action);
                    log.info("🛡️ Permission check - role: {}, resource: {}, action: {}, allowed: {}",
                            role, resource, action, hasPermission);

                    if (!hasPermission) {
                        log.warn("❌ Insufficient permissions for requested action");
                        throw new AuthorizationException("Insufficient permissions for requested action");
                    }

                    log.info("✅ JWT validation and authorization successful");
                    return new JwtClaims(userId, role);
                })
                .onErrorMap(ex -> {
                    log.warn("❌ JWT validation failed: {}", ex.getMessage());
                    return new AuthenticationException("Authentication failed: " + ex.getMessage(), ex);
                });
    }

    private Mono<ServerResponse> handleUnauthorized(Throwable error) {
        log.warn("Authorization failed: {}", error.getMessage());
        return ServerResponse.status(HttpStatus.UNAUTHORIZED)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of(
                    "error", "Unauthorized",
                    "message", "Authentication required or insufficient permissions",
                    "status", 401
                ));
    }

    private Mono<ServerResponse> handleError(Throwable error) {
        log.error("Request processing error: {}", error.getMessage(), error);

        // Check if it's a data integrity violation (e.g., unique constraint) - this is infrastructure-specific
        if (error instanceof org.springframework.dao.DataIntegrityViolationException) {
            return ServerResponse.status(HttpStatus.CONFLICT)
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(Map.of(
                        "error", "Conflict",
                        "message", error.getMessage(),
                        "status", 409,
                        "timestamp", java.time.LocalDateTime.now()
                    ));
        }

        // Delegate domain exceptions to centralized error handling utility
        return ErrorResponseUtil.handleDomainException(error);
    }

    private record JwtClaims(String userId, String role) {}
}
