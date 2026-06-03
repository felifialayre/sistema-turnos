package ar.uba.fi.ingsoft1.product_example.user;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/users")
@Tag(name = "1 - Users")
class UserRestController {

    private final UserService userService;
    private final String frontendUrl;

    @Autowired
    UserRestController(
            UserService userService,
            @Value("${app.frontend.url}") String frontendUrl
    ) {
        this.userService = userService;
        this.frontendUrl = frontendUrl;
    }

    @PostMapping(produces = "application/json")
    @Operation(summary = "Create a new user")
    @ApiResponse(responseCode = "200", description = "Registration started, confirmation email sent")
    @ApiResponse(responseCode = "400", description = "Email already registered", content = @Content)
    ResponseEntity<String> signUp(
            @Valid @NonNull @RequestBody UserCreateDTO data
    ) throws MethodArgumentNotValidException {
        userService.createUser(data);
        return ResponseEntity.ok("Registro iniciado. Por favor, revisá tu email para confirmar la cuenta.");
    }

    @PostMapping("/resend-confirmation")
    @Operation(summary = "Resend confirmation email")
    ResponseEntity<String> resendConfirmation(@RequestBody java.util.Map<String, String> body) {
        userService.resendConfirmation(body.get("email"));
        return ResponseEntity.ok("Email de confirmación reenviado correctamente.");
    }

    @GetMapping("/confirm")
    @Operation(summary = "Confirm user email via token")
    @ApiResponse(responseCode = "302", description = "Redirect to frontend after confirmation")
    ResponseEntity<Void> confirm(@RequestParam("token") String token) {
        try {
            TokenDTO tokens = userService.confirmUser(token);
            String url = frontendUrl + "/email-confirmed"
                    + "?access=" + tokens.accessToken()
                    + "&refresh=" + tokens.refreshToken();
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create(url))
                    .build();
        } catch (org.springframework.web.server.ResponseStatusException ex) {
            String errorParam = ex.getStatusCode().value() == 409
                    ? "already_confirmed"
                    : "invalid_token";
            String url = frontendUrl + "/email-confirmed?error=" + errorParam;
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create(url))
                    .build();
        }
    }
}
