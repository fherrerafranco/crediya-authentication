package crediya.authentication.api.config;

import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

@Slf4j
@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "routes.paths")
public class RoutePathsConfig {
    private String users;
    private String login;
    private String authorize;

    @PostConstruct
    public void init() {
        log.info("🏗️ RoutePathsConfig bean created - users: {}, login: {}, authorize: {}",
                users, login, authorize);
    }
}