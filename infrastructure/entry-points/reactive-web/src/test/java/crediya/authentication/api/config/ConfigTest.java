package crediya.authentication.api.config;

import crediya.authentication.api.Handler;
import crediya.authentication.api.RouterRest;
import crediya.authentication.api.auth.AuthenticationHandler;
import crediya.authentication.api.auth.AuthenticationService;
import crediya.authentication.api.config.RoutePathsConfig;
import crediya.authentication.api.config.AuthorizationProperties;
import crediya.authentication.api.dto.UserResponse;
import crediya.authentication.api.exception.GlobalExceptionHandler;
import crediya.authentication.api.mapper.UserMapper;
import crediya.authentication.model.auth.gateways.PasswordEncoder;
import crediya.authentication.usecase.user.UserUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.validation.Validator;
import reactor.core.publisher.Flux;

import java.math.BigDecimal;

import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import org.springframework.security.oauth2.jwt.Jwt;
import reactor.core.publisher.Mono;

@ContextConfiguration(classes = {RouterRest.class, Handler.class, GlobalExceptionHandler.class, AuthenticationHandler.class})
@WebFluxTest
@EnableConfigurationProperties({RoutePathsConfig.class, AuthorizationProperties.class})
@Import({CorsConfig.class, SecurityHeadersConfig.class, ConfigTest.TestSecurityConfig.class})
@TestPropertySource(properties = {
    "routes.paths.users=/api/v1/users",
    "routes.paths.login=/api/v1/login",
    "routes.paths.authorize=/api/v1/authorize",
    "cors.allowed-origins=*",
    "authorization.resources.user-management.CREATE=ADMIN",
    "authorization.resources.user-management.VIEW_ALL=ADMIN"
})
class ConfigTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private UserUseCase userUseCase;
    
    @MockitoBean
    private UserMapper userMapper;
    
    @MockitoBean
    private Validator validator;
    
    @MockitoBean
    private PasswordEncoder passwordEncoder;
    
    @MockitoBean
    private AuthenticationHandler authenticationHandler;
    
    @MockitoBean
    private AuthenticationService authenticationService;

    @MockitoBean
    private org.springframework.security.oauth2.jwt.ReactiveJwtDecoder reactiveJwtDecoder;

    private final String validToken = "Bearer eyJhbGciOiJIUzM4NCIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJhZG1pbi11c2VyIiwicm9sZSI6IkFETUlOIiwiaWF0IjoxNzE2MjM5MDIyfQ.example";

    private final UserResponse userResponseOne = UserResponse.builder()
            .id("123456789")
            .firstName("John")
            .lastName("Doe")
            .phone("321654987")
            .identityDocument("123456789")
            .roleId(1)
            .baseSalary(new BigDecimal("1000000"))
            .birthDate("2000-01-01")
            .address("Street 123 #45-67")
            .email("john.doe@example.com")
            .build();

    private final UserResponse userResponseTwo = UserResponse.builder()
            .id("987654321")
            .firstName("Jane")
            .lastName("Smith")
            .phone("123987654")
            .identityDocument("987654321")
            .roleId(2)
            .baseSalary(new BigDecimal("75000"))
            .birthDate("1985-05-15")
            .address("456 Oak Ave")
            .email("jane.smith@example.com")
            .build();

    @BeforeEach
    void setUp() {
        // Mock JWT decoder to return a valid JWT with admin role
        Jwt mockJwt = mock(Jwt.class);
        when(mockJwt.getSubject()).thenReturn("admin-user");
        when(mockJwt.getClaimAsString("role")).thenReturn("ADMIN");
        when(reactiveJwtDecoder.decode(anyString())).thenReturn(Mono.just(mockJwt));

        // Mock UserUseCase.getUserById for authorization flow
        crediya.authentication.model.user.User mockAdminUser = mock(crediya.authentication.model.user.User.class);
        when(mockAdminUser.getId()).thenReturn("admin-user");
        when(mockAdminUser.getEmail()).thenReturn(mock(crediya.authentication.model.valueobjects.Email.class));
        when(mockAdminUser.getEmail().getValue()).thenReturn("admin@example.com");
        when(mockAdminUser.getIdentityDocument()).thenReturn("123456789");
        when(userUseCase.getUserById("admin-user")).thenReturn(Mono.just(mockAdminUser));

        // Mock the use case to return any domain objects (we don't care about structure)
        when(userUseCase.getAllUsers()).thenReturn(Flux.empty());
        // Mock the mapper to return the DTOs we want to test
        when(userMapper.toResponse(any())).thenReturn(userResponseOne, userResponseTwo);
    }

    @Test
    void corsConfigurationShouldAllowOrigins() {
        webTestClient.get()
                .uri("/api/v1/users")
                .header("Authorization", validToken)
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("Content-Security-Policy",
                        "default-src 'self'; frame-ancestors 'self'; form-action 'self'")
                .expectHeader().valueEquals("Strict-Transport-Security", "max-age=31536000;")
                .expectHeader().valueEquals("X-Content-Type-Options", "nosniff")
                .expectHeader().valueEquals("Server", "")
                .expectHeader().valueEquals("Cache-Control", "no-store")
                .expectHeader().valueEquals("Pragma", "no-cache")
                .expectHeader().valueEquals("Referrer-Policy", "strict-origin-when-cross-origin");
    }
    
    @Configuration
    static class TestSecurityConfig {
        @Bean
        SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http) {
            return http
                    .csrf(ServerHttpSecurity.CsrfSpec::disable)
                    .authorizeExchange(exchanges -> exchanges.anyExchange().permitAll())
                    .build();
        }
    }
}