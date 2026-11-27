package com.example.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import java.util.Base64;

@Configuration
public class JwtConfiguration {

    public static final String ISSUER = "animal-hotel";

    @Bean
    public JwtEncoder jwtEncoder(
            @Value("${JWT_SECRET_BASE64}") String secret
    ) {
        SecretKey key = createSecretKey(secret);

        return NimbusJwtEncoder.withSecretKey(key)
                .algorithm(MacAlgorithm.HS256)
                .build();
    }

    @Bean
    public ReactiveJwtDecoder jwtDecoder(
            @Value("${JWT_SECRET_BASE64}") String secret
    ) {
        SecretKey key = createSecretKey(secret);

        NimbusReactiveJwtDecoder decoder =
                NimbusReactiveJwtDecoder.withSecretKey(key)
                        .macAlgorithm(MacAlgorithm.HS256)
                        .build();

        decoder.setJwtValidator(
                JwtValidators.createDefaultWithIssuer(ISSUER)
        );

        return decoder;
    }

    private SecretKey createSecretKey(String secret) {

        byte[] decodedKey;

        try {
            decodedKey = Base64.getDecoder().decode(secret);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "JWT secret должен быть корректным Base64",
                    e
            );
        }

        if (decodedKey.length < 32) {
            throw new IllegalArgumentException(
                    "JWT secret должен содержать минимум 32 байта"
            );
        }

        return new SecretKeySpec(
                decodedKey,
                "HmacSHA256"
        );
    }
}