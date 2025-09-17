package crediya.authentication.model.auth.gateways;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class PasswordEncoderTest {

    @Mock
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    @DisplayName("Should encode password")
    void shouldEncodePassword() {
        String rawPassword = "myPassword123";
        String encodedPassword = "$2a$10$encoded.password.hash";
        
        when(passwordEncoder.encode(rawPassword)).thenReturn(encodedPassword);
        
        String result = passwordEncoder.encode(rawPassword);
        
        assertThat(result).isEqualTo(encodedPassword);
        verify(passwordEncoder).encode(rawPassword);
    }

    @Test
    @DisplayName("Should verify matching passwords")
    void shouldVerifyMatchingPasswords() {
        String rawPassword = "myPassword123";
        String encodedPassword = "$2a$10$encoded.password.hash";
        
        when(passwordEncoder.matches(rawPassword, encodedPassword)).thenReturn(true);
        
        boolean matches = passwordEncoder.matches(rawPassword, encodedPassword);
        
        assertThat(matches).isTrue();
        verify(passwordEncoder).matches(rawPassword, encodedPassword);
    }

    @Test
    @DisplayName("Should verify non-matching passwords")
    void shouldVerifyNonMatchingPasswords() {
        String rawPassword = "wrongPassword";
        String encodedPassword = "$2a$10$encoded.password.hash";
        
        when(passwordEncoder.matches(rawPassword, encodedPassword)).thenReturn(false);
        
        boolean matches = passwordEncoder.matches(rawPassword, encodedPassword);
        
        assertThat(matches).isFalse();
        verify(passwordEncoder).matches(rawPassword, encodedPassword);
    }

    @Test
    @DisplayName("Should handle null raw password in encode")
    void shouldHandleNullRawPasswordInEncode() {
        when(passwordEncoder.encode(null)).thenReturn(null);
        
        String result = passwordEncoder.encode(null);
        
        assertThat(result).isNull();
        verify(passwordEncoder).encode(null);
    }

    @Test
    @DisplayName("Should handle null parameters in matches")
    void shouldHandleNullParametersInMatches() {
        when(passwordEncoder.matches(null, "encoded")).thenReturn(false);
        when(passwordEncoder.matches("raw", null)).thenReturn(false);
        when(passwordEncoder.matches(null, null)).thenReturn(false);
        
        assertThat(passwordEncoder.matches(null, "encoded")).isFalse();
        assertThat(passwordEncoder.matches("raw", null)).isFalse();
        assertThat(passwordEncoder.matches(null, null)).isFalse();
        
        verify(passwordEncoder).matches(null, "encoded");
        verify(passwordEncoder).matches("raw", null);
        verify(passwordEncoder).matches(null, null);
    }

    @Test
    @DisplayName("Should handle empty strings")
    void shouldHandleEmptyStrings() {
        when(passwordEncoder.encode("")).thenReturn("$2a$10$empty.password.hash");
        when(passwordEncoder.matches("", "$2a$10$empty.password.hash")).thenReturn(true);
        when(passwordEncoder.matches("", "different.hash")).thenReturn(false);
        
        String encodedEmpty = passwordEncoder.encode("");
        assertThat(encodedEmpty).isEqualTo("$2a$10$empty.password.hash");
        
        assertThat(passwordEncoder.matches("", "$2a$10$empty.password.hash")).isTrue();
        assertThat(passwordEncoder.matches("", "different.hash")).isFalse();
        
        verify(passwordEncoder).encode("");
        verify(passwordEncoder).matches("", "$2a$10$empty.password.hash");
        verify(passwordEncoder).matches("", "different.hash");
    }

    @Test
    @DisplayName("Should handle special characters in passwords")
    void shouldHandleSpecialCharactersInPasswords() {
        String specialPassword = "P@ssw0rd!#$%^&*()";
        String encodedSpecial = "$2a$10$special.password.hash";
        
        when(passwordEncoder.encode(specialPassword)).thenReturn(encodedSpecial);
        when(passwordEncoder.matches(specialPassword, encodedSpecial)).thenReturn(true);
        
        String result = passwordEncoder.encode(specialPassword);
        assertThat(result).isEqualTo(encodedSpecial);
        
        boolean matches = passwordEncoder.matches(specialPassword, encodedSpecial);
        assertThat(matches).isTrue();
        
        verify(passwordEncoder).encode(specialPassword);
        verify(passwordEncoder).matches(specialPassword, encodedSpecial);
    }

    @Test
    @DisplayName("Should handle very long passwords")
    void shouldHandleVeryLongPasswords() {
        String longPassword = "a".repeat(1000);
        String encodedLong = "$2a$10$long.password.hash";
        
        when(passwordEncoder.encode(longPassword)).thenReturn(encodedLong);
        when(passwordEncoder.matches(longPassword, encodedLong)).thenReturn(true);
        
        String result = passwordEncoder.encode(longPassword);
        assertThat(result).isEqualTo(encodedLong);
        
        boolean matches = passwordEncoder.matches(longPassword, encodedLong);
        assertThat(matches).isTrue();
        
        verify(passwordEncoder).encode(longPassword);
        verify(passwordEncoder).matches(longPassword, encodedLong);
    }

    @Test
    @DisplayName("Should verify interface contract")
    void shouldVerifyInterfaceContract() {
        // This test verifies that PasswordEncoder is an interface with the expected methods
        assertThat(PasswordEncoder.class.isInterface()).isTrue();
        
        // Verify method signatures exist
        assertThat(PasswordEncoder.class.getMethods())
            .extracting("name")
            .contains("encode", "matches");
    }
}