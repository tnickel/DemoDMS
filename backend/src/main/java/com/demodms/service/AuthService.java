package com.demodms.service;

import com.demodms.config.AppProperties;
import com.demodms.model.User;
import com.demodms.repository.UserRepository;
import com.demodms.util.ApiException;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties appProperties;
    private final AuditService auditService;

    @Transactional
    public User register(String username, String email, String password) {
        if (userRepository.existsByUsername(username)) {
            throw ApiException.conflict("Benutzername bereits vergeben.");
        }
        if (userRepository.existsByEmail(email)) {
            throw ApiException.conflict("E-Mail bereits registriert.");
        }
        User user = User.builder()
            .username(username).email(email)
            .passwordHash(passwordEncoder.encode(password))
            .isActive(true).build();
        user = userRepository.save(user);
        auditService.log(user.getId(), "register", "USER", user.getId());
        return user;
    }

    @Transactional(readOnly = true)
    public String login(String username, String password) {
        User user = userRepository.findByUsername(username)
            .orElseThrow(() -> ApiException.badRequest("Ungültige Anmeldedaten."));
        if (!user.getIsActive()) throw ApiException.forbidden("Konto deaktiviert.");
        if (!passwordEncoder.matches(password, user.getPasswordHash()))
            throw ApiException.badRequest("Ungültige Anmeldedaten.");
        auditService.log(user.getId(), "login", "USER", user.getId());
        return generateToken(user);
    }

    public UUID validateToken(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(getSigningKey()).build()
                .parseSignedClaims(token).getPayload();
            return UUID.fromString(claims.getSubject());
        } catch (JwtException e) {
            throw ApiException.forbidden("Ungültiges Token.");
        }
    }

    private String generateToken(User user) {
        Date now = new Date();
        return Jwts.builder().subject(user.getId().toString())
            .claim("username", user.getUsername())
            .issuedAt(now).expiration(new Date(now.getTime() + appProperties.getJwt().getExpirationMs()))
            .signWith(getSigningKey()).compact();
    }

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(appProperties.getJwt().getSecret().getBytes(StandardCharsets.UTF_8));
    }
}
