package crediya.authentication.model.role;

import crediya.authentication.model.exception.ValidationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RoleTypeTest {

    @Test
    @DisplayName("Should have all required role types")
    void shouldHaveAllRequiredRoleTypes() {
        RoleType[] roleTypes = RoleType.values();
        
        assertThat(roleTypes).hasSize(3);
        assertThat(roleTypes).contains(
            RoleType.ADMIN,
            RoleType.ADVISOR,
            RoleType.CUSTOMER
        );
    }
    
    @Test
    @DisplayName("Should have correct IDs and names")
    void shouldHaveCorrectIdsAndNames() {
        assertThat(RoleType.ADMIN.getId()).isEqualTo(1);
        assertThat(RoleType.ADMIN.getName()).isEqualTo("ADMIN");
        
        assertThat(RoleType.ADVISOR.getId()).isEqualTo(2);
        assertThat(RoleType.ADVISOR.getName()).isEqualTo("ADVISOR");
        
        assertThat(RoleType.CUSTOMER.getId()).isEqualTo(3);
        assertThat(RoleType.CUSTOMER.getName()).isEqualTo("CUSTOMER");
    }
    
    @Test
    @DisplayName("Should convert from name correctly")
    void shouldConvertFromNameCorrectly() {
        assertThat(RoleType.fromName("ADMIN")).isEqualTo(RoleType.ADMIN);
        assertThat(RoleType.fromName("ADVISOR")).isEqualTo(RoleType.ADVISOR);
        assertThat(RoleType.fromName("CUSTOMER")).isEqualTo(RoleType.CUSTOMER);
        
        // Case insensitive
        assertThat(RoleType.fromName("admin")).isEqualTo(RoleType.ADMIN);
        assertThat(RoleType.fromName("Admin")).isEqualTo(RoleType.ADMIN);
        assertThat(RoleType.fromName("ADMIN")).isEqualTo(RoleType.ADMIN);
    }
    
    @Test
    @DisplayName("Should throw ValidationException for null or invalid names")
    void shouldThrowValidationExceptionForNullOrInvalidNames() {
        assertThatThrownBy(() -> RoleType.fromName(null))
            .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> RoleType.fromName(""))
            .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> RoleType.fromName("INVALID"))
            .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> RoleType.fromName("SUPER_ADMIN"))
            .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> RoleType.fromName("user"))
            .isInstanceOf(ValidationException.class);
    }
    
    @Test
    @DisplayName("Should convert from integer ID correctly")
    void shouldConvertFromIntegerIdCorrectly() {
        assertThat(RoleType.fromId(1)).isEqualTo(RoleType.ADMIN);
        assertThat(RoleType.fromId(2)).isEqualTo(RoleType.ADVISOR);
        assertThat(RoleType.fromId(3)).isEqualTo(RoleType.CUSTOMER);
    }
    
    @Test
    @DisplayName("Should convert from ID string correctly")
    void shouldConvertFromIdStringCorrectly() {
        assertThat(RoleType.fromId("1")).isEqualTo(RoleType.ADMIN);
        assertThat(RoleType.fromId("2")).isEqualTo(RoleType.ADVISOR);
        assertThat(RoleType.fromId("3")).isEqualTo(RoleType.CUSTOMER);
    }
    
    @Test
    @DisplayName("Should throw ValidationException for null or invalid IDs")
    void shouldThrowValidationExceptionForNullOrInvalidIds() {
        assertThatThrownBy(() -> RoleType.fromId(null))
            .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> RoleType.fromId(""))
            .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> RoleType.fromId("0"))
            .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> RoleType.fromId("4"))
            .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> RoleType.fromId("99"))
            .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> RoleType.fromId("invalid"))
            .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> RoleType.fromId("1.5"))
            .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> RoleType.fromId("-1"))
            .isInstanceOf(ValidationException.class);
    }
    
    @Test
    @DisplayName("Should handle edge cases for fromId")
    void shouldHandleEdgeCasesForFromId() {
        assertThatThrownBy(() -> RoleType.fromId(" "))
            .isInstanceOf(ValidationException.class);
        assertThatThrownBy(() -> RoleType.fromId("  1  "))
            .isInstanceOf(ValidationException.class); // Whitespace not trimmed
        assertThat(RoleType.fromId("01")).isEqualTo(RoleType.ADMIN); // Leading zero, but parses as 1
        assertThatThrownBy(() -> RoleType.fromId("1abc"))
            .isInstanceOf(ValidationException.class); // Mixed characters
        assertThatThrownBy(() -> RoleType.fromId("abc1"))
            .isInstanceOf(ValidationException.class); // Mixed characters
        assertThatThrownBy(() -> RoleType.fromId(" 1 "))
            .isInstanceOf(ValidationException.class); // Spaces around number
    }
    
    @Test
    @DisplayName("Should support enum equality and hashCode")
    void shouldSupportEnumEqualityAndHashCode() {
        RoleType admin1 = RoleType.ADMIN;
        RoleType admin2 = RoleType.fromId("1");
        
        assertThat(admin1).isEqualTo(admin2);
        assertThat(admin1.hashCode()).isEqualTo(admin2.hashCode());
        
        assertThat(admin1).isNotEqualTo(RoleType.CUSTOMER);
        assertThat(admin1.hashCode()).isNotEqualTo(RoleType.CUSTOMER.hashCode());
    }
    
    @Test
    @DisplayName("Should maintain enum order")
    void shouldMaintainEnumOrder() {
        RoleType[] roleTypes = RoleType.values();
        
        assertThat(roleTypes[0]).isEqualTo(RoleType.ADMIN);
        assertThat(roleTypes[1]).isEqualTo(RoleType.ADVISOR);
        assertThat(roleTypes[2]).isEqualTo(RoleType.CUSTOMER);
    }
    
    @Test
    @DisplayName("Should have proper toString representation")
    void shouldHaveProperToStringRepresentation() {
        assertThat(RoleType.ADMIN.toString()).isEqualTo("ADMIN");
        assertThat(RoleType.ADVISOR.toString()).isEqualTo("ADVISOR");
        assertThat(RoleType.CUSTOMER.toString()).isEqualTo("CUSTOMER");
    }
    
    @Test
    @DisplayName("Should be able to convert from enum name")
    void shouldBeAbleToConvertFromEnumName() {
        RoleType roleType = RoleType.valueOf("ADMIN");
        assertThat(roleType).isEqualTo(RoleType.ADMIN);
        assertThat(roleType.getId()).isEqualTo(1);
        assertThat(roleType.getName()).isEqualTo("ADMIN");
    }
}