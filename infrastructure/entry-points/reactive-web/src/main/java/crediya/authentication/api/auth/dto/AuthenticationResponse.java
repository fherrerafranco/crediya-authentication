package crediya.authentication.api.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Authentication response containing JWT token information")
public class AuthenticationResponse {
    
    @JsonProperty("token")
    @Schema(description = "JWT access token", example = "eyJhbGciOiJIUzUxMiJ9...")
    private String token;
    
    @JsonProperty("tokenType")
    @Schema(description = "Type of the token", example = "Bearer")
    @Builder.Default
    private String tokenType = "Bearer";
    
    @JsonProperty("expiresIn")
    @Schema(description = "Token expiration time in seconds", example = "86400")
    @Builder.Default
    private Long expiresIn = 86400L; // 24 hours in seconds
}