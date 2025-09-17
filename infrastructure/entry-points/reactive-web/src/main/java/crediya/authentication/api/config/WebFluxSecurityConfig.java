package crediya.authentication.api.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;

import jakarta.annotation.PostConstruct;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

@Slf4j
@Configuration
@EnableWebFluxSecurity
@RequiredArgsConstructor
public class WebFluxSecurityConfig {

    private final RoutePathsConfig routePaths;

    @Value("${jwt.secret}")
    private String jwtSecret;

    @PostConstruct
    public void init() {
        log.info("🏗️ WebFluxSecurityConfig bean created with RoutePathsConfig dependency");
    }

    @Bean
    public ReactiveJwtDecoder jwtDecoder() {
        log.info("🔐 Configuring JWT decoder with secret length: {} chars", jwtSecret.length());
        SecretKeySpec secretKey = new SecretKeySpec(jwtSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA384");
        return NimbusReactiveJwtDecoder.withSecretKey(secretKey)
                .macAlgorithm(org.springframework.security.oauth2.jose.jws.MacAlgorithm.HS384)
                .build();
    }

    @Bean
    public SecurityWebFilterChain securityFilterChain(ServerHttpSecurity http) {
        log.info("🛡️ Configuring Security Filter Chain");
        log.info("📍 Public paths - Login: {}, Authorize: {}", routePaths.getLogin(), routePaths.getAuthorize());
        log.info("🔒 Protected path - Users: {}", routePaths.getUsers());

        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(ServerHttpSecurity.CorsSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtDecoder(jwtDecoder())))
                .authorizeExchange(exchanges -> exchanges
                        // Public endpoints - no authentication required
                        .pathMatchers(routePaths.getLogin()).permitAll()
                        .pathMatchers(routePaths.getAuthorize()).permitAll()
                        .pathMatchers("/swagger-ui/**", "/v3/api-docs/**", "/webjars/**", "/swagger-ui.html").permitAll()
                        .pathMatchers("/actuator/health", "/actuator/prometheus").permitAll()

                        // Protected endpoints - require authentication
                        .pathMatchers(routePaths.getUsers()).authenticated()

                        // All other requests require authentication
                        .anyExchange().authenticated()
                )
                .build();
    }
}