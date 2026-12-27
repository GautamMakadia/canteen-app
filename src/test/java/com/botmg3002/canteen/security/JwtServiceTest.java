package com.botmg3002.canteen.security;

import java.time.Duration;
import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import com.botmg3002.canteen.model.UserRole;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private static final String TEST_SECRET = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";
    private static final String ISSUER = "canteen-app-test";

    @Test
    void generatesAndConvertsAdminTokenWithCanteenClaim() {
        SecretKey key = new SecretKeySpec(Base64.getDecoder().decode(TEST_SECRET), "HmacSHA256");
        JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(ISSUER));

        JwtProperties props = new JwtProperties(TEST_SECRET, ISSUER, Duration.ofHours(1));
        JwtService jwtService = new JwtService(encoder, props);
        JwtAuthConverter converter = new JwtAuthConverter();

        AuthenticatedUser admin = new AuthenticatedUser(
                10L, "admin@example.com", UserRole.ADMIN, null, 2L, 5L);

        String token = jwtService.generateAccessToken(admin);
        Jwt decoded = decoder.decode(token);
        AbstractAuthenticationToken auth = converter.convert(decoded);

        assertEquals(admin, auth.getPrincipal());
        assertTrue(auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
    }

    @Test
    void generatesAndConvertsCustomerTokenWithCustomerClaim() {
        SecretKey key = new SecretKeySpec(Base64.getDecoder().decode(TEST_SECRET), "HmacSHA256");
        JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        JwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        JwtProperties props = new JwtProperties(TEST_SECRET, ISSUER, Duration.ofMinutes(30));
        JwtService jwtService = new JwtService(encoder, props);
        JwtAuthConverter converter = new JwtAuthConverter();

        AuthenticatedUser customer = new AuthenticatedUser(
                42L, "alice@example.com", UserRole.CUSTOMER, 7L, null, null);

        String token = jwtService.generateAccessToken(customer);
        Jwt decoded = decoder.decode(token);
        AbstractAuthenticationToken auth = converter.convert(decoded);

        assertEquals(customer, auth.getPrincipal());
        assertTrue(auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_CUSTOMER")));
    }
}
