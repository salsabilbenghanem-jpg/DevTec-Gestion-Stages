package org.fsegs.stages.services;

import lombok.RequiredArgsConstructor;
import org.fsegs.stages.config.AppProperties;
import org.fsegs.stages.enums.Role;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class JwtService {
    private final JwtEncoder encoder;
    private final AppProperties props;

    public record Jeton(String valeur, LocalDateTime expiration) {}

    public Jeton generer(String login, Role role, String nomComplet) {
        Instant maintenant = Instant.now();
        Instant expiration = maintenant.plus(props.jwt().ttlMinutes(), ChronoUnit.MINUTES);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("devtec-stages")
                .issuedAt(maintenant)
                .expiresAt(expiration)
                .subject(login)
                .claim("role", role.name())
                .claim("nom", nomComplet)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new Jeton(token, LocalDateTime.ofInstant(expiration, ZoneId.systemDefault()));
    }
}
