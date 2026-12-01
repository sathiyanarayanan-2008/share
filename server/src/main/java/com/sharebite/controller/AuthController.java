package com.sharebite.controller;

import com.sharebite.config.JwtUtil;
import com.sharebite.dto.AuthRequest;
import com.sharebite.dto.AuthResponse;
import com.sharebite.dto.ForgotPasswordRequest;
import com.sharebite.dto.RegisterRequest;
import com.sharebite.dto.ResetPasswordRequest;
import com.sharebite.dto.SetupPasswordRequest;
import com.sharebite.exception.ResourceNotFoundException;
import com.sharebite.exception.UnauthorizedException;
import com.sharebite.model.User;
import com.sharebite.repository.UserRepository;
import com.sharebite.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;

    @Value("${sharebite.demo.password:Password123!}")
    private String demoPassword;

    @Value("${sharebite.demo.allow-admin-login:false}")
    private boolean allowAdminDemoLogin;

    @Value("${sharebite.admin.email:sathyaviji2008@gmail.com}")
    private String adminEmail;

    @Value("${sharebite.admin.seed-password:}")
    private String adminSeedPassword;

    public AuthController(AuthService authService, UserRepository userRepository, JwtUtil jwtUtil) {
        this.authService = authService;
        this.userRepository = userRepository;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody AuthRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.ok(authService.register(request));
    }

    @GetMapping("/setup-status")
    public ResponseEntity<Map<String, Boolean>> getSetupStatus(@RequestParam String email) {
        return ResponseEntity.ok(Map.of("setupRequired", authService.isPasswordSetupRequired(email)));
    }

    @PostMapping("/setup-password")
    public ResponseEntity<AuthResponse> setupPassword(@Valid @RequestBody SetupPasswordRequest request) {
        return ResponseEntity.ok(authService.setupInitialPassword(request));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, Object>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        return ResponseEntity.ok(authService.initiateForgotPassword(request));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, Object>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        return ResponseEntity.ok(authService.resetPassword(request));
    }

    @GetMapping("/me")
    public ResponseEntity<AuthResponse> getProfile(@AuthenticationPrincipal User currentUser) {
        if (currentUser == null) {
            throw new ResourceNotFoundException("No authenticated session");
        }
        User user = authService.getById(currentUser.getId());
        String token = jwtUtil.generateToken(user);
        return ResponseEntity.ok(new AuthResponse(
                token, user.getId(), user.getName(), user.getEmail(),
                user.getRole(), user.getVerificationStatus(), user.getPhone(),
                user.getOrganisationId(), null
        ));
    }

    @PostMapping("/demo-login/{role}")
    public ResponseEntity<AuthResponse> demoLogin(@PathVariable String role) {
        String email;
        String password;
        switch (role.toUpperCase()) {
            case "DONOR" -> {
                email = "donor@sharebite.demo";
                password = demoPassword;
            }
            case "NGO" -> {
                email = "ngo@sharebite.demo";
                password = demoPassword;
            }
            case "VOLUNTEER" -> {
                email = "volunteer@sharebite.demo";
                password = demoPassword;
            }
            case "ADMIN" -> {
                if (!allowAdminDemoLogin || adminSeedPassword == null || adminSeedPassword.isBlank()) {
                    throw new UnauthorizedException("Administrator demo access is disabled in public deployments.");
                }
                email = adminEmail;
                password = adminSeedPassword;
            }
            default -> throw new IllegalArgumentException("Unknown role for demo login: " + role);
        }

        return ResponseEntity.ok(authService.login(new AuthRequest(email, password)));
    }
}
