package ar.uba.fi.ingsoft1.product_example.user.core.controller;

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
import org.springframework.web.bind.annotation.*;

import ar.uba.fi.ingsoft1.product_example.shared.exception.DuplicateResourceException;
import ar.uba.fi.ingsoft1.product_example.shared.exception.InvalidDomainException;
import ar.uba.fi.ingsoft1.product_example.user.core.service.UserService;
import ar.uba.fi.ingsoft1.product_example.user.core.dto.UserCreateDTO;
import ar.uba.fi.ingsoft1.product_example.user.auth.dto.TokenDTO;

import java.net.URI;
import java.util.Map;

@RestController
@RequestMapping("/users")
@Tag(name = "1 - Users")
public class UserRestController {

    private final UserService userService;
    private final String frontendUrl;

    @Autowired
    public UserRestController(
            UserService userService,
            @Value("${app.frontend.url:http://localhost:5173}") String frontendUrl
    ) {
        this.userService = userService;
        this.frontendUrl = frontendUrl;
    }

    @PostMapping(produces = "application/json")
    @Operation(summary = "Create a new user")
    @ApiResponse(responseCode = "200", description = "Registration started, confirmation email sent")
    @ApiResponse(responseCode = "400", description = "Email already registered", content = @Content)
    public ResponseEntity<String> signUp(
            @Valid @NonNull @RequestBody UserCreateDTO data
    ) throws MethodArgumentNotValidException {
        userService.createUser(data);
        return ResponseEntity.ok("Registro iniciado. Por favor, revisá tu email para confirmar la cuenta.");
    }

    @PostMapping("/resend-confirmation")
    @Operation(summary = "Resend confirmation email")
    public ResponseEntity<String> resendConfirmation(@RequestBody Map<String, String> body) {
        userService.resendConfirmation(body.get("email"));
        return ResponseEntity.ok("Email de confirmación reenviado correctamente.");
    }

    @GetMapping("/confirm")
    @Operation(summary = "Confirm user email via token")
    @ApiResponse(responseCode = "302", description = "Redirect to frontend after confirmation")
    public ResponseEntity<Void> confirm(@RequestParam("token") String token) {
        try {
            TokenDTO tokens = userService.confirmUser(token);
            String url = frontendUrl + "/email-confirmed"
                    + "?access=" + tokens.accessToken()
                    + "&refresh=" + tokens.refreshToken();
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create(url))
                    .build();
        } catch (DuplicateResourceException ex) {
            String url = frontendUrl + "/email-confirmed?error=already_confirmed";
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create(url))
                    .build();
        } catch (InvalidDomainException ex) {
            String url = frontendUrl + "/email-confirmed?error=invalid_token";
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create(url))
                    .build();
        }
    }
}