package in.travel.planner;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Locale;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import in.travel.planner.AuthController.*;

@Service
class AuthService {
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private final UserRepository users;
    private final BCryptPasswordEncoder passwords;
    private final JwtEncoder encoder;
    private final int minutes;

    AuthService(UserRepository users, BCryptPasswordEncoder passwords, JwtEncoder encoder,
                @Value("${app.token-minutes}") int minutes) {
        this.users = users;
        this.passwords = passwords;
        this.encoder = encoder;
        this.minutes = minutes;
    }

    // Legacy Blob records were keyed by a digest. No plaintext email was stored.
    private java.util.Optional<User> lookup(String email) {
        String normalized = email.strip().toLowerCase(Locale.ROOT);
        return users.findByEmail(normalized).or(() -> {
            try {
                byte[] digest = java.security.MessageDigest.getInstance("SHA-256")
                    .digest(normalized.getBytes(StandardCharsets.UTF_8));
                return users.findByEmail("sha256:" + java.util.HexFormat.of().formatHex(digest));
            } catch (java.security.NoSuchAlgorithmException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    private void checkLength(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > 72)
            throw Problem.invalid("password", "Use at most 72 bytes for the password.");
    }

    @Transactional
    public Session register(Registration form) {
        checkLength(form.password());
        var user = new User();
        user.name = form.name().strip();
        user.email = form.email().toLowerCase(Locale.ROOT);
        if (lookup(user.email).isPresent()) throw Problem.conflict("That email is already registered.");
        user.passwordHash = passwords.encode(form.password());
        users.save(user);
        log.info("Registered user id={}", user.id);
        return issue(user);
    }

    Session login(Login form) {
        checkLength(form.password());
        var user = lookup(form.email());
        if (user.isEmpty() || !passwords.matches(form.password(), user.get().passwordHash))
            throw new Problem(401, null, "Incorrect email or password.");
        return issue(user.get());
    }

    Session issue(User user) {
        var now = Instant.now();
        var expires = now.plusSeconds(60L * minutes);
        var claims = JwtClaimsSet.builder().issuer("travel-planner").subject(user.id.toString())
            .issuedAt(now).expiresAt(expires).build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new Session(user.name, token, expires.getEpochSecond() * 1000);
    }
}
