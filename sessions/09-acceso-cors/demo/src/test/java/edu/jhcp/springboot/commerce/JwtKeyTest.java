package edu.jhcp.springboot.commerce;

import edu.jhcp.springboot.commerce.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;

class JwtKeyTest {
    private final SecurityConfig config = new SecurityConfig();

    @Test
    void usesTheRequestedPlainTextWithoutBase64Decoding() {
        String secret = "secret-key-commerce-jhcp-spring-boot";
        var key = config.jwtKey(secret);
        assertArrayEquals(secret.getBytes(StandardCharsets.UTF_8), key.getEncoded());
        assertEquals(36, key.getEncoded().length);
        assertEquals("HmacSHA256", key.getAlgorithm());
    }

    @Test
    void rejectsShortAndBlankKeysWithConfigurationMessage() {
        for (String secret : new String[]{"jhcp-spring-boot", "", " ".repeat(32), "a".repeat(31)}) {
            var error = assertThrows(IllegalArgumentException.class, () -> config.jwtKey(secret));
            assertTrue(error.getMessage().contains("32 bytes UTF-8"));
        }
    }

    @Test
    void countsUtf8BytesAndAcceptsTheMinimum() {
        assertEquals(32, config.jwtKey("a".repeat(32)).getEncoded().length);
        assertEquals(32, config.jwtKey("ñ".repeat(16)).getEncoded().length);
    }
}
