package com.botmg3002.canteen.security;

import java.util.List;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import com.botmg3002.canteen.model.UserRole;

@Component
public class JwtAuthConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        String subject = jwt.getSubject();
        String roleClaim = jwt.getClaimAsString(JwtService.CLAIM_ROLE);
        if (subject == null || subject.isBlank() || roleClaim == null || roleClaim.isBlank()) {
            throw new BadJwtException("JWT is missing required subject or role claim");
        }

        Long userId;
        UserRole role;
        try {
            userId = Long.parseLong(subject);
            role = UserRole.valueOf(roleClaim);
        } catch (IllegalArgumentException ex) {
            throw new BadJwtException("JWT contains invalid subject or role claim", ex);
        }

        AuthenticatedUser principal = new AuthenticatedUser(
                userId,
                jwt.getClaimAsString(JwtService.CLAIM_EMAIL),
                role,
                toLongClaim(jwt, JwtService.CLAIM_CUSTOMER_ID),
                toLongClaim(jwt, JwtService.CLAIM_STAFF_ID),
                toLongClaim(jwt, JwtService.CLAIM_CANTEEN_ID));

        return new UsernamePasswordAuthenticationToken(
                principal,
                jwt,
                List.of(new SimpleGrantedAuthority("ROLE_" + role.name())));
    }

    private Long toLongClaim(Jwt jwt, String claimName) {
        Object value = jwt.getClaims().get(claimName);
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.parseLong(value.toString());
    }
}
