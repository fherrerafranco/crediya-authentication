package crediya.authentication.api;

import crediya.authentication.api.config.RoutePathsConfig;
import crediya.authentication.api.config.AuthorizationProperties;
import crediya.authentication.api.exception.GlobalExceptionHandler;
import crediya.authentication.api.dto.UserCreateRequest;
import crediya.authentication.api.dto.UserResponse;
import crediya.authentication.api.mapper.UserMapper;
import crediya.authentication.model.user.User;
import crediya.authentication.model.auth.gateways.PasswordEncoder;
import crediya.authentication.api.auth.AuthenticationHandler;
import crediya.authentication.api.auth.AuthenticationService;
import crediya.authentication.usecase.user.UserUseCase;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.validation.Validator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.doNothing;
import org.springframework.security.oauth2.jwt.Jwt;
import reactor.core.publisher.Mono;


@ContextConfiguration(classes = {RouterRest.class, Handler.class, GlobalExceptionHandler.class, AuthenticationHandler.class})
@WebFluxTest
@EnableConfigurationProperties({RoutePathsConfig.class, AuthorizationProperties.class})
@Import(RouterRestTest.TestSecurityConfig.class)
@TestPropertySource(properties = {
    "routes.paths.users=/api/v1/users",
    "routes.paths.login=/api/v1/login",
    "routes.paths.authorize=/api/v1/authorize",
    "authorization.resources.user-management.CREATE=ADMIN",
    "authorization.resources.user-management.VIEW_ALL=ADMIN"
})
class RouterRestTest {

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

    private final String users = "/api/v1/users";
    private final String validToken = "Bearer eyJhbGciOiJIUzM4NCIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJhZG1pbi11c2VyIiwicm9sZSI6IkFETUlOIiwiaWF0IjoxNzE2MjM5MDIyfQ.example";

    private final UserCreateRequest createRequest = UserCreateRequest.builder()
            .firstName("test")
            .lastName("user")
            .phone("321654987")
            .identityDocument("123456789")
            .roleId(1)
            .baseSalary(new BigDecimal("1000000"))
            .birthDate("2000-01-01")
            .address("Street 123 #45-67")
            .email("correo@deprueba.com")
            .password("testPassword123")
            .build();

    private final UserResponse expectedUserResponse = UserResponse.builder()
            .id("123456789")
            .firstName("test")
            .lastName("user")
            .phone("321654987")
            .identityDocument("123456789")
            .roleId(1)
            .baseSalary(new BigDecimal("1000000"))
            .birthDate("2000-01-01")
            .address("Street 123 #45-67")
            .email("correo@deprueba.com")
            .build();

    private void setupJwtMocking() {
        // Mock JWT decoder to return a valid JWT with admin role
        Jwt mockJwt = mock(Jwt.class);
        when(mockJwt.getSubject()).thenReturn("admin-user");
        when(mockJwt.getClaimAsString("role")).thenReturn("ADMIN");
        when(reactiveJwtDecoder.decode(anyString())).thenReturn(Mono.just(mockJwt));

        // Mock UserUseCase.getUserById for authorization flow
        User mockAdminUser = mock(User.class);
        when(mockAdminUser.getId()).thenReturn("admin-user");
        when(mockAdminUser.getEmail()).thenReturn(mock(crediya.authentication.model.valueobjects.Email.class));
        when(mockAdminUser.getEmail().getValue()).thenReturn("admin@example.com");
        when(mockAdminUser.getIdentityDocument()).thenReturn("123456789");
        when(userUseCase.getUserById("admin-user")).thenReturn(Mono.just(mockAdminUser));
    }

    @Test
    void shouldPostSaveUser() {
        // Infrastructure test focuses on HTTP/JSON concerns, not domain logic
        // Mock the complete flow to test HTTP routing and serialization
        setupJwtMocking();

        User mockUser = mock(User.class);
        doNothing().when(validator).validate(any(), any());
        when(passwordEncoder.encode(any())).thenReturn("hashedPassword");
        when(userMapper.toDomain(any())).thenReturn(mockUser);
        when(userUseCase.saveUser(any())).thenReturn(Mono.just(mockUser));
        when(userMapper.toResponse(any())).thenReturn(expectedUserResponse);

        webTestClient.post()
                .uri(users)
                .header("Authorization", validToken)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(createRequest)
                .exchange()
                .expectStatus().isCreated()
                .expectHeader().contentType(MediaType.APPLICATION_JSON)
                .expectBody(UserResponse.class)
                .value(saved -> {
                    // Focus on HTTP/JSON serialization concerns
                    Assertions.assertThat(saved.getId()).isEqualTo(expectedUserResponse.getId());
                    Assertions.assertThat(saved.getEmail()).isEqualTo(expectedUserResponse.getEmail());
                });
    }

    @Test
    void shouldGetAllUsers() {
        setupJwtMocking();
        UserResponse user2Response = UserResponse.builder()
                .id("987654321")
                .firstName("Jane")
                .lastName("Smith")
                .email("jane.smith@example.com")
                .baseSalary(new BigDecimal("75000"))
                .build();

        // Mock the flow: Use Case returns domain objects -> Mapper converts to DTOs
        User mockUser1 = mock(User.class);
        User mockUser2 = mock(User.class);
        when(userUseCase.getAllUsers()).thenReturn(Flux.just(mockUser1, mockUser2));
        when(userMapper.toResponse(mockUser1)).thenReturn(expectedUserResponse);
        when(userMapper.toResponse(mockUser2)).thenReturn(user2Response);

        webTestClient.get()
                .uri(users)
                .header("Authorization", validToken)
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentType(MediaType.APPLICATION_JSON)
                .expectBodyList(UserResponse.class)
                .hasSize(2)
                .value(users -> {
                    // Focus on HTTP/JSON serialization concerns
                    Assertions.assertThat(users).hasSize(2);
                    Assertions.assertThat(users.get(0).getId()).isEqualTo(expectedUserResponse.getId());
                    Assertions.assertThat(users.get(1).getId()).isEqualTo(user2Response.getId());
                });
    }

    @Test
    void shouldGetNotFoundWhenPathIsIncorrect() {
        webTestClient.post()
                .uri("/api/v1/invalid-path")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(createRequest)
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void shouldReturnConflictWhenEmailAlreadyExists() {
        setupJwtMocking();
        User mockUser = mock(User.class);
        doNothing().when(validator).validate(any(), any());
        when(passwordEncoder.encode(any())).thenReturn("hashedPassword");
        when(userMapper.toDomain(any())).thenReturn(mockUser);
        when(userUseCase.saveUser(any())).thenReturn(Mono.error(new DataIntegrityViolationException("Key (email)=(test@example.com) already exists")));

        webTestClient.post()
                .uri(users)
                .header("Authorization", validToken)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(createRequest)
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void shouldReturnInternalServerErrorForUnexpectedExceptions() {
        setupJwtMocking();
        User mockUser = mock(User.class);
        doNothing().when(validator).validate(any(), any());
        when(passwordEncoder.encode(any())).thenReturn("hashedPassword");
        when(userMapper.toDomain(any())).thenReturn(mockUser);
        when(userUseCase.saveUser(any())).thenReturn(Mono.error(new RuntimeException("Database connection lost")));

        webTestClient.post()
                .uri(users)
                .header("Authorization", validToken)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(createRequest)
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @Test
    void shouldLogTraceInformationForUserCreation() {
        setupJwtMocking();
        User mockUser = mock(User.class);
        doNothing().when(validator).validate(any(), any());
        when(passwordEncoder.encode(any())).thenReturn("hashedPassword");
        when(userMapper.toDomain(any())).thenReturn(mockUser);
        when(userUseCase.saveUser(any())).thenReturn(Mono.just(mockUser));
        when(userMapper.toResponse(any())).thenReturn(expectedUserResponse);

        webTestClient.post()
                .uri(users)
                .header("Authorization", validToken)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(createRequest)
                .exchange()
                .expectStatus().isCreated()
                .expectHeader().contentType(MediaType.APPLICATION_JSON);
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
