package edu.jhcp.springboot.commerce.controller;

import edu.jhcp.springboot.commerce.dto.*;
import edu.jhcp.springboot.commerce.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticación")
@ApiResponse(responseCode = "401", description = "Credenciales o token inválidos",
        content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
public class AuthController {
    private final AuthService authService;
    public AuthController(AuthService authService) { this.authService = authService; }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión", description = "Público. Verifica credenciales antes de emitir JWT.")
    @ApiResponse(responseCode = "200", description = "JWT emitido", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Entrada inválida",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ValidationProblemDetail.class)))
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        TokenResponse token = authService.login(request);
        return ResponseEntity.ok(token);
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Consultar mi identidad", description = "Requiere token válido. No devuelve contraseñas ni el token.")
    @ApiResponse(responseCode = "200", description = "Usuario autenticado", useReturnTypeSchema = true)
    public UserResponse me(Authentication authentication) {
        java.util.List<String> roles = new java.util.ArrayList<>();
        for (org.springframework.security.core.GrantedAuthority authority : authentication.getAuthorities()) {
            if (authority.getAuthority().startsWith("ROLE_")) {
                roles.add(authority.getAuthority().substring("ROLE_".length()));
            }
        }
        return new UserResponse(authentication.getName(), roles);
    }
}
