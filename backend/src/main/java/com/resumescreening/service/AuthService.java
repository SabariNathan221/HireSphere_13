package com.resumescreening.service;

import com.resumescreening.core.Passwords;
import com.resumescreening.domain.AppUser;
import com.resumescreening.domain.UserSession;
import com.resumescreening.exception.ApiException;
import com.resumescreening.repository.AppUserRepository;
import com.resumescreening.repository.UserSessionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {
    public record User(Long id, String username, String fullName, String role) {
    }

    public record Login(String token, User user) {
    }

    private record Failures(int count, Instant since) {
    }

    private final AppUserRepository users;
    private final UserSessionRepository sessions;
    private final Map<String, Failures> failures = new ConcurrentHashMap<>();

    public AuthService(AppUserRepository users, UserSessionRepository sessions) {
        this.users = users;
        this.sessions = sessions;
    }

    public boolean needsSetup() {
        return users.count() == 0;
    }

    /** The first account becomes the administrator; afterwards only an administrator may add users. */
    @Transactional
    public synchronized User register(String username, String fullName, String password, User actor) {
        boolean first = users.count() == 0;
        if (!first && (actor == null || !actor.role().equals("ADMIN"))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only an administrator can add users.");
        }
        if (username == null || !username.matches("[A-Za-z0-9._@-]{3,80}")) {
            throw ApiException.badRequest("Username needs 3-80 letters, digits or . _ @ -");
        }
        if (password == null || password.length() < 8 || password.length() > 200) {
            throw ApiException.badRequest("Password needs 8 to 200 characters.");
        }
        if (users.findByUsernameIgnoreCase(username).isPresent()) {
            throw ApiException.conflict("That username is taken.");
        }
        String name = fullName == null || fullName.isBlank() ? username : fullName.strip();
        if (name.length() > 120) {
            throw ApiException.badRequest("Name is too long.");
        }
        return view(users.save(new AppUser(username, name, Passwords.hash(password), first ? "ADMIN" : "RECRUITER")));
    }

    @Transactional
    public Login login(String username, String password) {
        String key = String.valueOf(username).toLowerCase();
        Failures f = failures.get(key);
        if (f != null && f.count() >= 5 && f.since().isAfter(Instant.now().minus(Duration.ofMinutes(5)))) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many attempts. Try again in a few minutes.");
        }
        AppUser user = users.findByUsernameIgnoreCase(key).orElse(null);
        if (user == null || password == null || !Passwords.matches(password, user.getPasswordHash())) {
            if (failures.size() > 10_000) {
                failures.clear();
            }
            failures.merge(key, new Failures(1, Instant.now()),
                    (a, b) -> a.since().isBefore(Instant.now().minus(Duration.ofMinutes(5)))
                            ? b : new Failures(a.count() + 1, a.since()));
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Wrong username or password.");
        }
        failures.remove(key);
        String token = Passwords.newToken();
        sessions.save(new UserSession(Passwords.sha256(token), user, Instant.now().plus(Duration.ofHours(12))));
        return new Login(token, view(user));
    }

    @Transactional(readOnly = true)
    public Optional<User> authenticate(String token) {
        return sessions.findById(Passwords.sha256(token))
                .filter(s -> s.getExpiresAt().isAfter(Instant.now()))
                .map(s -> view(s.getUser()));
    }

    @Transactional
    public void logout(String token) {
        sessions.findById(Passwords.sha256(token)).ifPresent(sessions::delete);
    }

    private static User view(AppUser u) {
        return new User(u.getId(), u.getUsername(), u.getFullName(), u.getRole());
    }
}
