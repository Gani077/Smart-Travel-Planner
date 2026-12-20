package in.travel.planner;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.*;

@Configuration
class SecurityConfig {
    @Bean BCryptPasswordEncoder passwords() { return new BCryptPasswordEncoder(11); }

    @Bean SecretKey key(@Value("${app.secret}") String secret) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) throw new IllegalStateException("JWT_SECRET must contain at least 32 bytes");
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean JwtEncoder encoder(SecretKey key) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    @Bean JwtDecoder decoder(SecretKey key) {
        var decoder = NimbusJwtDecoder.withSecretKey(key).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
            new JwtTimestampValidator(Duration.ZERO), new JwtIssuerValidator("travel-planner"),
            new JwtClaimValidator<Object>("exp", java.util.Objects::nonNull),
            new JwtClaimValidator<String>("sub", s -> s != null && s.matches("[1-9][0-9]{0,17}"))));
        return decoder;
    }

    @Profile("!import")
    @Bean SecurityFilterChain security(HttpSecurity http, @Value("${app.origins}") List<String> origins) throws Exception {
        var cors = new CorsConfiguration();
        if (origins.stream().anyMatch(origin -> origin.contains("*")))
            throw new IllegalArgumentException("Specify exact frontend origins");
        cors.setAllowedOrigins(origins);
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        // Only explicit bearer headers authenticate a request. There is no login cookie.
        return http.csrf(csrf -> csrf.disable())
            .cors(c -> c.configurationSource(request -> cors))
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a
                .requestMatchers("/", "/index.html", "/assets/**", "/goa.jpg", "/manarola.jpg", "/moraine.jpg", "/mark.svg").permitAll()
                .requestMatchers("/api/auth/register", "/api/auth/login").denyAll()
                .requestMatchers("/api/auth/demo", "/api/health", "/error")
                .permitAll().anyRequest().authenticated())
            .oauth2ResourceServer(o -> o.jwt(j -> {}).authenticationEntryPoint((req, res, ex) -> {
                ApiErrors.log.warn("Rejected unauthenticated request");
                res.setStatus(401);
                res.setContentType("application/json");
                res.getWriter().write("{\"message\":\"Please sign in again.\",\"fields\":{}}");
            })).build();
    }
}
