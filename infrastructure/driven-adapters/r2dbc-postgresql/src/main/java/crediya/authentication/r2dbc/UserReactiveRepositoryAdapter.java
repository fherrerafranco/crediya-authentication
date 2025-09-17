package crediya.authentication.r2dbc;

import crediya.authentication.model.user.User;
import crediya.authentication.model.valueobjects.Email;
import crediya.authentication.model.valueobjects.Salary;
import crediya.authentication.model.user.gateways.UserRepository;
import crediya.authentication.r2dbc.entity.UserEntity;
import crediya.authentication.r2dbc.helper.ReactiveAdapterOperations;
import lombok.extern.slf4j.Slf4j;
import org.reactivecommons.utils.ObjectMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import java.util.UUID;

@Slf4j
@Repository
public class UserReactiveRepositoryAdapter extends ReactiveAdapterOperations<
        User,
        UserEntity,
        UUID,
        UserReactiveRepository
>implements UserRepository {
    
    private final UserReactiveRepository userReactiveRepository;
    private final TransactionalOperator transactionalOperator;
    
    public UserReactiveRepositoryAdapter(UserReactiveRepository repository, ObjectMapper mapper, TransactionalOperator transactionalOperator) {
        super(repository, mapper, UserReactiveRepositoryAdapter::entityToDomain);
        this.userReactiveRepository = repository;
        this.transactionalOperator = transactionalOperator;
    }
    
    private static User entityToDomain(UserEntity entity) {
        if (entity == null) {
            return null;
        }
        
        return User.builder()
                .id(entity.getId() != null ? entity.getId().toString() : null)
                .firstName(entity.getFirstName())
                .lastName(entity.getLastName())
                .email(entity.getEmail() != null ? Email.of(entity.getEmail()) : null)
                .identityDocument(entity.getIdentityDocument())
                .phone(entity.getPhone())
                .roleId(entity.getRoleId())
                .passwordHash(entity.getPasswordHash())
                .baseSalary(entity.getBaseSalary() != null ? Salary.of(entity.getBaseSalary()) : null)
                .birthDate(entity.getBirthDate())
                .address(entity.getAddress())
                .build();
    }
    
    @Override
    protected UserEntity toData(User user) {
        if (user == null) {
            return null;
        }
        
        return UserEntity.builder()
                .id(user.getId() != null && !user.getId().trim().isEmpty() ? UUID.fromString(user.getId()) : null)
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail() != null ? user.getEmail().getValue() : null)
                .identityDocument(user.getIdentityDocument())
                .phone(user.getPhone())
                .roleId(user.getRoleId())
                .passwordHash(user.getPasswordHash())
                .baseSalary(user.getBaseSalary() != null ? user.getBaseSalary().getValue() : null)
                .birthDate(user.getBirthDate())
                .address(user.getAddress())
                .build();
    }

    @Override
    public Mono<User> save(User user) {
        if (user == null) {
            return Mono.error(new IllegalArgumentException("User cannot be null"));
        }
        
        log.info("Saving user with email: {}", user.getEmail());
        
        // For new entities (ID is null), don't set ID - let database handle INSERT
        UserEntity userEntity = toData(user);
        if (userEntity.getId() == null) {
            log.debug("New user detected - will perform INSERT operation");
            // Don't set ID here - R2DBC will recognize this as INSERT
        } else {
            log.debug("Existing user detected - will perform UPDATE operation for ID: {}", userEntity.getId());
        }
        return userReactiveRepository.save(userEntity)
                .map(UserReactiveRepositoryAdapter::entityToDomain)
                .doOnSuccess(savedUser -> log.info("Successfully saved user with id: {}", savedUser.getId()))
                .doOnError(error -> log.error("Database save operation failed for user with email: {}, error: {}", 
                        user.getEmail(), error.getMessage()))
                .as(transactionalOperator::transactional);
    }

    @Override
    public Flux<User> getAll() {
        log.info("Retrieving all users from database");
        return super.findAll()
                .doOnError(error -> log.error("Database query failed for getAllUsers: {}", error.getMessage()));
    }

    @Override
    public Mono<User> findByEmail(String email) {
        log.info("Finding user by email: {}", email);
        return userReactiveRepository.findByEmail(email)
                .map(UserReactiveRepositoryAdapter::entityToDomain)
                .doOnSuccess(user -> log.info("Successfully found user with email: {}", email))
                .doOnError(error -> log.error("Database query failed for findByEmail: {}", error.getMessage()));
    }

    @Override
    public Mono<Boolean> existsByEmail(Email email) {
        return userReactiveRepository.existsByEmail(email.getValue())
                .doOnError(error -> log.error("Error checking email existence: {}", error.getMessage()));
    }

    @Override
    public Mono<User> findById(String id) {
        if (id == null || id.trim().isEmpty()) {
            return Mono.empty();
        }

        try {
            UUID uuid = UUID.fromString(id);
            log.info("Finding user by id: {}", id);
            return userReactiveRepository.findById(uuid)
                    .map(UserReactiveRepositoryAdapter::entityToDomain)
                    .doOnSuccess(user -> log.info("Successfully found user with id: {}", id))
                    .doOnError(error -> log.error("Database query failed for findById: {}", error.getMessage()));
        } catch (IllegalArgumentException e) {
            log.warn("Invalid UUID format: {}", id);
            return Mono.empty();
        }
    }

}
