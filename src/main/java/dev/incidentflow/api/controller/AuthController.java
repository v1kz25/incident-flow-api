package dev.incidentflow.api.controller;

import dev.incidentflow.api.dto.LoginRequest;
import dev.incidentflow.api.dto.LoginResponse;
import dev.incidentflow.api.dto.UserResponse;
import dev.incidentflow.api.security.AccountPrincipal;
import dev.incidentflow.api.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints de autenticación.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Inicia sesión y devuelve un JWT.
     *
     * @param request credenciales
     * @return token y usuario
     */
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    /**
     * Devuelve el usuario autenticado.
     *
     * @param principal usuario de la petición
     * @return datos de la cuenta
     */
    @GetMapping("/me")
    public ResponseEntity<UserResponse> me(@AuthenticationPrincipal AccountPrincipal principal) {
        return ResponseEntity.ok(authService.currentUser(principal));
    }
}
