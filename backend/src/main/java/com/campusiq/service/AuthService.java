package com.campusiq.service;

import com.campusiq.domain.*;
import com.campusiq.dto.*;
import com.campusiq.repository.*;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final JwtEncoder encoder;
    private final LoginThrottle throttle;
    private final long minutes;
    private final String dummyHash;
    public AuthService(UserRepository users, PasswordEncoder passwords, JwtEncoder encoder, LoginThrottle throttle,
                       @Value("${app.token-minutes}") long minutes) {
        this.users=users; this.passwords=passwords; this.encoder=encoder; this.throttle=throttle; this.minutes=minutes;
        this.dummyHash=passwords.encode(UUID.randomUUID().toString());
    }
    public record LoginResult(String accessToken, long expiresIn, Views.UserView user) {}
    @Transactional(readOnly=true)
    public LoginResult login(Requests.Login input,String ip) {
        String email=input.email().strip().toLowerCase(Locale.ROOT);
        throttle.check("ip:"+ip); throttle.check("email:"+email);
        var user=users.findByEmail(email).orElse(null);
        boolean valid=passwords.matches(input.password(),user==null?dummyHash:user.getPasswordHash());
        if (!valid || user==null || !user.isActive()) throw new BadCredentialsException("Invalid credentials");
        throttle.clear("email:"+email);
        var now=Instant.now();
        var claims=JwtClaimsSet.builder().issuer("campusiq").subject(user.getId().toString()).audience(List.of("campusiq-web"))
            .issuedAt(now).expiresAt(now.plusSeconds(minutes*60)).claim("role",user.getRole().name()).claim("ver",user.getTokenVersion()).build();
        String token=encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),claims)).getTokenValue();
        return new LoginResult(token,minutes*60,Views.user(user));
    }
    @Transactional(readOnly=true)
    public Views.UserView me(long id) { return Views.user(users.findById(id).orElseThrow()); }
    @Transactional
    public void logout(long id) { var u=users.findById(id).orElseThrow(); u.setTokenVersion(u.getTokenVersion()+1); }
    @Transactional
    public void password(long id,Requests.Password input) {
        var u=users.findById(id).orElseThrow();
        if (!passwords.matches(input.currentPassword(),u.getPasswordHash())) throw new BadCredentialsException("Invalid credentials");
        validatePassword(input.newPassword());
        u.setPasswordHash(passwords.encode(input.newPassword())); u.setTokenVersion(u.getTokenVersion()+1);
    }
    public static void validatePassword(String value) {
        if (value==null || value.length()<12 || value.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Password must be at least 12 characters and at most 72 UTF-8 bytes.");
    }
}
