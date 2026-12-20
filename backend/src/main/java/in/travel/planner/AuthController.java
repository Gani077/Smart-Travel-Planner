package in.travel.planner;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

@RestController
@RequestMapping("/api/auth")
class AuthController {
    record Registration(@NotBlank @Size(max=80) String name, @NotBlank @Email @Size(max=254) String email,
                        @NotBlank @Size(min=8,max=72) String password) {}
    record Login(@NotBlank @Email @Size(max=254) String email, @NotBlank @Size(max=72) String password) {}
    record Session(String name, String token, long expiresAt) {}
    private final AuthService auth;
    AuthController(AuthService auth) { this.auth = auth; }

    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
    Session register(@Valid @RequestBody Registration form) { return auth.register(form); }

    @PostMapping("/login")
    Session login(@Valid @RequestBody Login form) { return auth.login(form); }
}
