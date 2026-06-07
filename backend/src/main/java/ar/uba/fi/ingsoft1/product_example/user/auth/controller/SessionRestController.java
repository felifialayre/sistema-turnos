package ar.uba.fi.ingsoft1.product_example.user.auth.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import ar.uba.fi.ingsoft1.product_example.user.auth.service.AuthService;
import ar.uba.fi.ingsoft1.product_example.user.auth.dto.UserLoginDTO;
import ar.uba.fi.ingsoft1.product_example.user.auth.dto.RefreshDTO;
import ar.uba.fi.ingsoft1.product_example.user.auth.dto.TokenDTO;

@RestController
@RequestMapping("/sessions")
@Tag(name = "2 - Sessions")
@RequiredArgsConstructor
public class SessionRestController {

    private final AuthService authService;

    @PostMapping(produces = "application/json")
    @Operation(summary = "Log in, creating a new session")
    @ResponseStatus(HttpStatus.CREATED)
    @ApiResponse(responseCode = "401", description = "Invalid username or password supplied", content = @Content)
    public TokenDTO login(@Valid @NonNull @RequestBody UserLoginDTO data) throws MethodArgumentNotValidException {
        return authService.loginUser(data)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    @PutMapping(produces = "application/json")
    @Operation(summary = "Refresh a session")
    @ResponseStatus(HttpStatus.OK)
    @ApiResponse(responseCode = "401", description = "Invalid refresh token supplied", content = @Content)
    public TokenDTO refresh(@Valid @NonNull @RequestBody RefreshDTO data) throws MethodArgumentNotValidException {
        return authService.refresh(data)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}