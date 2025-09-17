package crediya.authentication.api.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class AuthorizationPropertiesTest {

    private AuthorizationProperties authorizationProperties;

    @BeforeEach
    void setUp() {
        authorizationProperties = new AuthorizationProperties();

        // Set up test data similar to application.yaml
        Map<String, Map<String, List<String>>> resources = Map.of(
            "loan-applications", Map.of(
                "CREATE", List.of("CUSTOMER"),
                "UPDATE", List.of("ADVISOR", "ADMIN"),
                "VIEW_ALL", List.of("ADVISOR", "ADMIN"),
                "VIEW_OWN", List.of("CUSTOMER", "ADVISOR", "ADMIN")
            ),
            "user-management", Map.of(
                "CREATE", List.of("ADMIN"),
                "UPDATE", List.of("ADMIN"),
                "VIEW_ALL", List.of("ADMIN")
            )
        );

        authorizationProperties.setResources(resources);
    }

    @Test
    @DisplayName("Should return allowed roles for valid resource and action")
    void shouldReturnAllowedRolesForValidResourceAndAction() {
        List<String> allowedRoles = authorizationProperties.getAllowedRoles("loan-applications", "CREATE");

        assertThat(allowedRoles).containsExactly("CUSTOMER");
    }

    @Test
    @DisplayName("Should return multiple allowed roles for action")
    void shouldReturnMultipleAllowedRolesForAction() {
        List<String> allowedRoles = authorizationProperties.getAllowedRoles("loan-applications", "UPDATE");

        assertThat(allowedRoles).containsExactlyInAnyOrder("ADVISOR", "ADMIN");
    }

    @Test
    @DisplayName("Should return empty list for non-existent resource")
    void shouldReturnEmptyListForNonExistentResource() {
        List<String> allowedRoles = authorizationProperties.getAllowedRoles("non-existent", "CREATE");

        assertThat(allowedRoles).isEmpty();
    }

    @Test
    @DisplayName("Should return empty list for non-existent action")
    void shouldReturnEmptyListForNonExistentAction() {
        List<String> allowedRoles = authorizationProperties.getAllowedRoles("loan-applications", "DELETE");

        assertThat(allowedRoles).isEmpty();
    }

    @Test
    @DisplayName("Should return empty list when resources is null")
    void shouldReturnEmptyListWhenResourcesIsNull() {
        authorizationProperties.setResources(null);

        List<String> allowedRoles = authorizationProperties.getAllowedRoles("loan-applications", "CREATE");

        assertThat(allowedRoles).isEmpty();
    }
}