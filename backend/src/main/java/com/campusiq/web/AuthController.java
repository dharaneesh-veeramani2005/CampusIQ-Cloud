package com.campusiq.web;
import com.campusiq.dto.*;
import com.campusiq.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/auth") @RequiredArgsConstructor
public class AuthController {
    private final AuthService auth;
    @PostMapping("/login") public AuthService.LoginResult login(@Valid @RequestBody Requests.Login input,HttpServletRequest request) { return auth.login(input,request.getRemoteAddr()); }
    @GetMapping("/me") public Views.UserView me(@AuthenticationPrincipal Jwt jwt) { return auth.me(Long.parseLong(jwt.getSubject())); }
    @PostMapping("/logout") @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void logout(@AuthenticationPrincipal Jwt jwt) { auth.logout(Long.parseLong(jwt.getSubject())); }
    @PutMapping("/password") @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT)
    public void password(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody Requests.Password input) { auth.password(Long.parseLong(jwt.getSubject()),input); }
}
