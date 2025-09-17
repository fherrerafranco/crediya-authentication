package crediya.authentication.api.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuthorizationResponse {
    private boolean authorized;
    private UserContextResponse userContext;
    private String message;

    public static AuthorizationResponse authorized(UserContextResponse userContext) {
        return new AuthorizationResponse(true, userContext, "Access granted");
    }

    public static AuthorizationResponse denied(String message) {
        return new AuthorizationResponse(false, null, message);
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserContextResponse {
        private String userId;
        private String email;
        private String identityDocument;
        private String role;
    }
}