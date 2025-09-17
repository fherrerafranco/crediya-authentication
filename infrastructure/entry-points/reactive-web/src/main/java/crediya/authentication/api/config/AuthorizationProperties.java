package crediya.authentication.api.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Data
@Component
@ConfigurationProperties(prefix = "authorization")
public class AuthorizationProperties {
    private Map<String, Map<String, List<String>>> resources;

    public List<String> getAllowedRoles(String resource, String action) {
        if (resources == null) {
            return List.of();
        }

        Map<String, List<String>> resourceActions = resources.get(resource);
        if (resourceActions == null) {
            return List.of();
        }

        return resourceActions.getOrDefault(action, List.of());
    }

    public boolean hasPermission(String roleName, String resource, String action) {
        if (roleName == null || resource == null || action == null) {
            return false;
        }

        List<String> allowedRoles = getAllowedRoles(resource, action);
        return allowedRoles.contains(roleName.toUpperCase());
    }
}