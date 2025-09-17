package crediya.authentication.api.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;

@Slf4j
@Service
public class JwtTokenService {
    
    private final String jwtSecret;
    private final Long jwtExpirationMinutes;
    private final String jwtIssuer;
    private final String jwtAudience;
    
    public JwtTokenService(
            @Value("${jwt.secret}") String jwtSecret,
            @Value("${jwt.expiration:86400000}") Long jwtExpirationMs, // Default 24 hours in ms
            @Value("${jwt.issuer:crediya-auth-service}") String jwtIssuer,
            @Value("${jwt.audience:crediya-app}") String jwtAudience) {
        this.jwtSecret = jwtSecret;
        this.jwtExpirationMinutes = jwtExpirationMs / 1000 / 60; // Convert to minutes
        this.jwtIssuer = jwtIssuer;
        this.jwtAudience = jwtAudience;
    }

    public String generateToken(String userId, String roleName) {
        log.debug("Generating JWT token for user: {} with role: {}", userId, roleName);

        Instant now = Instant.now();
        Instant expiration = now.plus(jwtExpirationMinutes, ChronoUnit.MINUTES);

        String token = Jwts.builder()
                .subject(userId)
                .claim("role", roleName)
                .issuer(jwtIssuer)
                .audience().add(jwtAudience).and()
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiration))
                .id(UUID.randomUUID().toString())
                .signWith(getSigningKey())
                .compact();

        log.debug("JWT token generated successfully for user: {}", userId);
        return token;
    }

    public boolean validateToken(String token) {
        if (token == null || token.trim().isEmpty()) {
            log.warn("Received null or empty token for validation");
            return false;
        }
        
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(getSigningKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            
            boolean isValid = !claims.getExpiration().before(new Date());
            log.debug("Token validation result: {} for user: {}", isValid, claims.getSubject());
            return isValid;
            
        } catch (JwtException e) {
            log.warn("JWT validation failed: {}", e.getMessage());
            return false;
        } catch (Exception e) {
            log.error("Unexpected error during JWT validation", e);
            return false;
        }
    }

    public String getUserIdFromToken(String token) {
        try {
            Claims claims = getClaimsFromToken(token);
            return claims.getSubject();
        } catch (Exception e) {
            log.error("Failed to extract user ID from token", e);
            return null;
        }
    }

    public String getRoleFromToken(String token) {
        try {
            Claims claims = getClaimsFromToken(token);
            return claims.get("role", String.class);
        } catch (Exception e) {
            log.error("Failed to extract role from token", e);
            return null;
        }
    }

    private Claims getClaimsFromToken(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
    
    private SecretKey getSigningKey() {
        byte[] keyBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}