package crediya.authentication.api.auth.dto;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AuthorizationDtoTest {

    @Test
    @DisplayName("Should create AuthorizationRequest with all fields")
    void shouldCreateAuthorizationRequestWithAllFields() {
        AuthorizationRequest request = new AuthorizationRequest("token123", "loan-applications", "CREATE", "resource123");

        assertThat(request.getToken()).isEqualTo("token123");
        assertThat(request.getResource()).isEqualTo("loan-applications");
        assertThat(request.getAction()).isEqualTo("CREATE");
        assertThat(request.getResourceId()).isEqualTo("resource123");
    }

    @Test
    @DisplayName("Should create AuthorizationRequest with no-args constructor")
    void shouldCreateAuthorizationRequestWithNoArgsConstructor() {
        AuthorizationRequest request = new AuthorizationRequest();
        request.setToken("token123");
        request.setResource("loan-applications");
        request.setAction("CREATE");

        assertThat(request.getToken()).isEqualTo("token123");
        assertThat(request.getResource()).isEqualTo("loan-applications");
        assertThat(request.getAction()).isEqualTo("CREATE");
    }

    @Test
    @DisplayName("Should create authorized response")
    void shouldCreateAuthorizedResponse() {
        AuthorizationResponse.UserContextResponse userContext =
            new AuthorizationResponse.UserContextResponse("user123", "test@example.com", "12345", "ADMIN");

        AuthorizationResponse response = AuthorizationResponse.authorized(userContext);

        assertThat(response.isAuthorized()).isTrue();
        assertThat(response.getUserContext()).isEqualTo(userContext);
        assertThat(response.getMessage()).isEqualTo("Access granted");
    }

    @Test
    @DisplayName("Should create denied response")
    void shouldCreateDeniedResponse() {
        AuthorizationResponse response = AuthorizationResponse.denied("Insufficient permissions");

        assertThat(response.isAuthorized()).isFalse();
        assertThat(response.getUserContext()).isNull();
        assertThat(response.getMessage()).isEqualTo("Insufficient permissions");
    }

    @Test
    @DisplayName("Should create UserContextResponse with all fields")
    void shouldCreateUserContextResponseWithAllFields() {
        AuthorizationResponse.UserContextResponse userContext =
            new AuthorizationResponse.UserContextResponse("user123", "test@example.com", "12345", "ADMIN");

        assertThat(userContext.getUserId()).isEqualTo("user123");
        assertThat(userContext.getEmail()).isEqualTo("test@example.com");
        assertThat(userContext.getIdentityDocument()).isEqualTo("12345");
        assertThat(userContext.getRole()).isEqualTo("ADMIN");
    }
}