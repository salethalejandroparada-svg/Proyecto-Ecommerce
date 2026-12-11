package co.sena.ecommerce.controller;

import co.sena.ecommerce.service.AuthService;

import java.sql.SQLException;
import java.util.Map;
import java.util.Locale;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;

import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService = new AuthService();

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;

    public AuthController(
            AuthenticationManager authenticationManager,
            SecurityContextRepository securityContextRepository) {

        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
    }

    @PostMapping("/registro")
    public ResponseEntity<Map<String, String>> registrar(
            @RequestBody RegistroRequest request) throws SQLException {

        String mensaje = authService.registrar(
                request.nombre(),
                request.correo(),
                request.contrasena()
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(Map.of("mensaje", mensaje));
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(
            @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        if (request.correo() == null
                || request.correo().isBlank()
                || request.contrasena() == null
                || request.contrasena().isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Correo y contrasena obligatorios"
            );
        }

        String correo = request.correo()
                .trim()
                .toLowerCase(Locale.ROOT);

        try {

            Authentication authentication =
                    authenticationManager.authenticate(
                        new UsernamePasswordAuthenticationToken(
                            correo,
                            request.contrasena()
                        )
                    );

            // Proteccion contra fijacion de sesiones.
            if (httpRequest.getSession(false) != null) {
                httpRequest.changeSessionId();
            }

            SecurityContext context =
                    SecurityContextHolder.createEmptyContext();

            context.setAuthentication(authentication);

            SecurityContextHolder.setContext(context);

            securityContextRepository.saveContext(
                    context,
                    httpRequest,
                    httpResponse
            );

            // Invalida el token CSRF anterior al inicio de sesion.
            CookieCsrfTokenRepository.withHttpOnlyFalse()
                    .saveToken(null, httpRequest, httpResponse);

            return ResponseEntity.ok(Map.of(
                    "mensaje", "Autenticacion satisfactoria",
                    "correo", authentication.getName(),
                    "roles", authentication.getAuthorities()
                            .stream()
                            .map(authority -> authority.getAuthority())
                            .toList()
            ));

        } catch (BadCredentialsException exception) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Credenciales incorrectas"
            );
        }
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> usuarioActual(
            Authentication authentication) {

        return ResponseEntity.ok(Map.of(
                "correo", authentication.getName(),
                "roles", authentication.getAuthorities()
                        .stream()
                        .map(authority -> authority.getAuthority())
                        .toList()
        ));
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {

        return Map.of(
                "token", token.getToken(),
                "headerName", token.getHeaderName(),
                "parameterName", token.getParameterName()
        );
    }

    public record RegistroRequest(
            String nombre,
            String correo,
            String contrasena
    ) {}

    public record LoginRequest(
            String correo,
            String contrasena
    ) {}
}