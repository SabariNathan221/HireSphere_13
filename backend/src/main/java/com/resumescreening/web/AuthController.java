package com.resumescreening.web;

import com.resumescreening.config.AuthConfig;
import com.resumescreening.service.AuthService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    public record Credentials(String username, String password, String fullName) {
    }

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @GetMapping("/status")
    public Map<String, Boolean> status() {
        return Map.of("needsSetup", auth.needsSetup());
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthService.User register(@RequestBody Credentials c,
            @RequestAttribute(name = AuthConfig.USER, required = false) AuthService.User actor) {
        return auth.register(c.username(), c.fullName(), c.password(), actor);
    }

    @PostMapping("/login")
    public AuthService.Login login(@RequestBody Credentials c) {
        return auth.login(c.username(), c.password());
    }

    @GetMapping("/me")
    public AuthService.User me(@RequestAttribute(AuthConfig.USER) AuthService.User user) {
        return user;
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@RequestHeader("Authorization") String header) {
        auth.logout(header.substring(7));
    }
}
