package crediya.authentication.r2dbc.config;

import crediya.authentication.r2dbc.entity.UserEntity;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.r2dbc.mapping.event.BeforeConvertCallback;
import org.springframework.data.relational.core.sql.SqlIdentifier;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Slf4j
@Configuration
public class R2dbcConfig {

    @Bean
    BeforeConvertCallback<UserEntity> beforeConvertCallback() {
        return (entity, table) -> {
            if (entity.getId() == null) {
                UUID generatedId = UUID.randomUUID();
                entity.setId(generatedId);
                log.debug("Generated UUID for new UserEntity: {}", generatedId);
            }
            return Mono.just(entity);
        };
    }
}