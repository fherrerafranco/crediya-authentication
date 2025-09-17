package crediya.authentication.r2dbc;

import crediya.authentication.model.user.User;
import crediya.authentication.model.valueobjects.Email;
import crediya.authentication.model.valueobjects.Salary;
import crediya.authentication.r2dbc.entity.UserEntity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.reactivecommons.utils.ObjectMapper;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

import java.math.BigDecimal;
import java.util.UUID;

@ExtendWith(MockitoExtension.class)
class UserReactiveRepositoryAdapterTest {

    UserReactiveRepositoryAdapter repositoryAdapter;

    @Mock
    UserReactiveRepository repository;

    @Mock
    ObjectMapper mapper;

    @Mock
    TransactionalOperator transactionalOperator;

    @BeforeEach
    void setup() {
        repositoryAdapter = new UserReactiveRepositoryAdapter(repository, mapper, transactionalOperator);
    }

    @Test
    void shouldSaveUser() {
        UUID testUuid = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");
        
        UserEntity userEntity = UserEntity.builder()
                .id(testUuid)
                .firstName("test")
                .lastName("user")
                .roleId(1)
                .email("test@example.com")
                .baseSalary(new BigDecimal("1000000"))
                .build();

        User user = User.builder()
                .id(testUuid.toString())
                .firstName("test")
                .lastName("user")
                .roleId(1)
                .email(Email.of("test@example.com"))
                .baseSalary(Salary.of(new BigDecimal("1000000")))
                .build();

        when(repository.save(any(UserEntity.class))).thenReturn(Mono.just(userEntity));
        when(transactionalOperator.transactional(any(Mono.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Mono<User> result = repositoryAdapter.save(user);

        StepVerifier.create(result)
                .expectNextCount(1)
                .verifyComplete();
    }

    @Test
    void shouldFindByEmail() {
        UUID testUuid = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");
        String email = "test@example.com";
        
        UserEntity userEntity = UserEntity.builder()
                .id(testUuid)
                .email(email)
                .firstName("test")
                .roleId(1)
                .baseSalary(new BigDecimal("1000000"))
                .build();

        when(repository.findByEmail(email)).thenReturn(Mono.just(userEntity));

        Mono<User> result = repositoryAdapter.findByEmail(email);

        StepVerifier.create(result)
                .expectNextCount(1)
                .verifyComplete();
    }
}