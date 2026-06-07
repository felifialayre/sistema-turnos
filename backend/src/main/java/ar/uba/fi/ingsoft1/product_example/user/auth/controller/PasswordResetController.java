package ar.uba.fi.ingsoft1.product_example.user.auth.controller;

import ar.uba.fi.ingsoft1.product_example.user.auth.dto.ForgotPasswordDTO;
import ar.uba.fi.ingsoft1.product_example.user.auth.dto.ResetPasswordDTO;
import ar.uba.fi.ingsoft1.product_example.user.auth.service.PasswordResetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@Tag(name = "2 - Auth")
public class PasswordResetController {

    private final PasswordResetService passwordResetService;

    public PasswordResetController(PasswordResetService passwordResetService) {
        this.passwordResetService = passwordResetService;
    }

    @PostMapping("/forgot-password")
    @Operation(summary = "Request password reset email")
    public ResponseEntity<String> forgotPassword(@RequestBody ForgotPasswordDTO dto) {
        passwordResetService.requestReset(dto.email());
        return ResponseEntity.ok("Si el email está registrado, recibirás un enlace para restablecer tu contraseña.");
    }

    @PostMapping("/reset-password")
    @Operation(summary = "Reset password using token")
    public ResponseEntity<String> resetPassword(@RequestBody ResetPasswordDTO dto) {
        passwordResetService.resetPassword(dto.token(), dto.newPassword());
        return ResponseEntity.ok("Contraseña actualizada correctamente. Ya podés iniciar sesión.");
    }
}