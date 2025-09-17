package crediya.authentication.api.auth;

import crediya.authentication.api.auth.dto.AuthenticationRequest;
import crediya.authentication.api.auth.dto.AuthenticationResponse;
import crediya.authentication.api.auth.dto.AuthorizationRequest;
import crediya.authentication.api.auth.dto.AuthorizationResponse;
import crediya.authentication.api.config.AuthorizationProperties;
import crediya.authentication.usecase.user.UserUseCase;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.Jwt;
import crediya.authentication.model.exception.ValidationException;
import crediya.authentication.model.exception.AuthenticationException;
import crediya.authentication.api.util.ErrorResponseUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Validator;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

@Slf4j
@Component
public class AuthenticationHandler {
    
    private final AuthenticationService authenticationService;
    private final Validator validator;
    private final UserUseCase userUseCase;
    private final AuthorizationProperties authorizationProperties;
    private final ReactiveJwtDecoder jwtDecoder;

    public AuthenticationHandler(AuthenticationService authenticationService, Validator validator,
                               UserUseCase userUseCase, AuthorizationProperties authorizationProperties,
                               ReactiveJwtDecoder jwtDecoder) {
        this.authenticationService = authenticationService;
        this.validator = validator;
        this.userUseCase = userUseCase;
        this.authorizationProperties = authorizationProperties;
        this.jwtDecoder = jwtDecoder;
    }

    public Mono<ServerResponse> login(ServerRequest request) {

        return request.bodyToMono(AuthenticationRequest.class)
                .flatMap(this::validateRequest)
                .flatMap(authenticationService::authenticate)
                .flatMap(this::buildSuccessResponse)
                .onErrorResume(this::handleError)
                .doOnSuccess(response -> log.info("Login response sent successfully"))
                .doOnError(error -> log.error("Login request failed: {}", error.getMessage()));
    }
    
    private Mono<AuthenticationRequest> validateRequest(AuthenticationRequest request) {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(request, "authenticationRequest");
        validator.validate(request, bindingResult);
        
        if (bindingResult.hasErrors()) {
            StringBuilder errorMessage = new StringBuilder("Validation failed: ");
            bindingResult.getAllErrors().forEach(error -> 
                errorMessage.append(error.getDefaultMessage()).append("; "));
            
            log.warn("Validation failed for login request: {}", errorMessage);
            return Mono.error(new ValidationException(errorMessage.toString()));
        }
        
        return Mono.just(request);
    }
    
    private Mono<ServerResponse> buildSuccessResponse(AuthenticationResponse authResponse) {
        return ServerResponse.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(authResponse);
    }
    
    private Mono<ServerResponse> handleError(Throwable error) {
        log.error("Authentication request failed: {}", error.getMessage(), error);

        // Delegate to centralized error handling utility that follows clean architecture principles
        return ErrorResponseUtil.handleDomainException(error);
    }
    
    public Mono<ServerResponse> authorize(ServerRequest request) {
        return request.bodyToMono(AuthorizationRequest.class)
                .flatMap(this::validateAuthorizationRequest)
                .flatMap(authRequest -> {
                    log.info("Authorizing request for resource: {} action: {}", authRequest.getResource(), authRequest.getAction());

                    return validateJwtAndExtractClaims(authRequest.getToken())
                            .flatMap(jwtClaims -> {
                                String userId = jwtClaims.userId();
                                String role = jwtClaims.role();

                                // Check if role is authorized using centralized configuration
                                if (authorizationProperties.hasPermission(role, authRequest.getResource(), authRequest.getAction())) {
                                    return userUseCase.getUserById(userId)
                                            .map(user -> {
                                                AuthorizationResponse.UserContextResponse userContext =
                                                        new AuthorizationResponse.UserContextResponse(
                                                                user.getId(),
                                                                user.getEmail().getValue(),
                                                                user.getIdentityDocument(),
                                                                role
                                                        );
                                                return AuthorizationResponse.authorized(userContext);
                                            })
                                            .defaultIfEmpty(AuthorizationResponse.denied("User not found"));
                                } else {
                                    return Mono.just(AuthorizationResponse.denied("Insufficient permissions for requested action"));
                                }
                            })
                            .onErrorReturn(AuthorizationResponse.denied("Invalid or expired token"));
                })
                .flatMap(authResponse -> ServerResponse.ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue(authResponse))
                .onErrorResume(error -> {
                    log.error("Error during authorization", error);
                    AuthorizationResponse errorResponse = AuthorizationResponse.denied("Authorization error: " + error.getMessage());
                    return ServerResponse.badRequest()
                            .contentType(MediaType.APPLICATION_JSON)
                            .bodyValue(errorResponse);
                });
    }

    private Mono<AuthorizationRequest> validateAuthorizationRequest(AuthorizationRequest request) {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(request, "authorizationRequest");
        validator.validate(request, bindingResult);

        if (bindingResult.hasErrors()) {
            log.info("Authorization request failed validation: {}", bindingResult.getAllErrors());
            StringBuilder errorMessage = new StringBuilder("Validation failed: ");
            bindingResult.getAllErrors().forEach(error ->
                errorMessage.append(error.getDefaultMessage()).append("; "));
            return Mono.error(new ValidationException(errorMessage.toString()));
        }

        return Mono.just(request);
    }

    private Mono<JwtClaims> validateJwtAndExtractClaims(String token) {
        if (token == null || token.trim().isEmpty()) {
            return Mono.error(new AuthenticationException("Token is required"));
        }

        return jwtDecoder.decode(token)
                .map(jwt -> {
                    String userId = jwt.getSubject();
                    String role = jwt.getClaimAsString("role");

                    if (userId == null || role == null) {
                        throw new AuthenticationException("Missing required claims: userId or role");
                    }

                    return new JwtClaims(userId, role);
                })
                .onErrorMap(e -> {
                    log.debug("JWT validation failed: {}", e.getMessage());
                    return new AuthenticationException("Invalid or expired token: " + e.getMessage(), e);
                });
    }

    private record JwtClaims(String userId, String role) {}
}