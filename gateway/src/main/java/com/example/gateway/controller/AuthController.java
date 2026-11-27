package com.example.gateway.controller;

import com.example.gateway.config.JwtConfiguration;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;

import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private static final Logger log =
            LoggerFactory.getLogger(AuthController.class);

    private final JwtEncoder jwtEncoder;

    private final String username;
    private final String password;

    public AuthController(
            JwtEncoder jwtEncoder,
            @Value("${AUTH_USERNAME}") String username,
            @Value("${AUTH_PASSWORD}") String password
    ) {
        this.jwtEncoder = jwtEncoder;
        this.username = username;
        this.password = password;
    }

    @PostMapping("/token")
    public ResponseEntity<?> generateToken(
            @RequestBody LoginRequest request
    ) {

        if (request.username() == null || request.password() == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Username and password are required"));
        }

        boolean passwordMatches = MessageDigest.isEqual(
                request.password().getBytes(StandardCharsets.UTF_8),
                password.getBytes(StandardCharsets.UTF_8)
        );

        boolean usernameMatches =
                Objects.equals(request.username(), username);

        if (!usernameMatches || !passwordMatches) {

            log.warn(
                    "Failed authentication attempt for username={}",
                    request.username()
            );

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "error",
                            "Invalid username or password"
                    ));
        }

        Instant now = Instant.now();
        Instant expiresAt = now.plus(1, ChronoUnit.HOURS);

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(JwtConfiguration.ISSUER)
                .subject(username)
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim("roles", List.of("USER"))
                .build();

        JwsHeader header = JwsHeader.with(
                MacAlgorithm.HS256
        ).build();

        String token = jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();

        log.info("JWT successfully issued for user={}", username);

        return ResponseEntity.ok(
                new TokenResponse(
                        token,
                        "Bearer",
                        3600
                )
        );
    }

    public record LoginRequest(
            String username,
            String password
    ) {
    }

    public record TokenResponse(
            String accessToken,
            String tokenType,
            long expiresIn
    ) {
    }
}