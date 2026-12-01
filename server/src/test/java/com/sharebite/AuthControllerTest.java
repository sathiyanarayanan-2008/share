package com.sharebite;

import com.sharebite.config.JwtUtil;
import com.sharebite.dto.AuthRequest;
import com.sharebite.dto.AuthResponse;
import com.sharebite.dto.RegisterRequest;
import com.sharebite.dto.ResetPasswordRequest;
import com.sharebite.dto.SetupPasswordRequest;
import com.sharebite.exception.BadRequestException;
import com.sharebite.exception.UnauthorizedException;
import com.sharebite.model.Role;
import com.sharebite.model.User;
import com.sharebite.model.VerificationStatus;
import com.sharebite.repository.OrganisationRepository;
import com.sharebite.repository.UserRepository;
import com.sharebite.service.AuditService;
import com.sharebite.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private OrganisationRepository organisationRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private AuthService authService;

    private User sampleUser;

    @BeforeEach
    void setUp() {
        sampleUser = new User();
        sampleUser.setId("user-101");
        sampleUser.setName("Test Donor");
        sampleUser.setEmail("donor@test.com");
        sampleUser.setPasswordHash("$2a$10$hashedPasswordHere");
        sampleUser.setRole(Role.DONOR);
        sampleUser.setVerificationStatus(VerificationStatus.VERIFIED);
    }

    @Test
    @DisplayName("Successful login verifies BCrypt password and returns JWT auth response")
    void testSuccessfulLogin() {
        when(userRepository.findByEmail("donor@test.com")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("ValidPassword123!", "$2a$10$hashedPasswordHere")).thenReturn(true);
        when(jwtUtil.generateToken(sampleUser)).thenReturn("sample.jwt.token.here");

        AuthRequest request = new AuthRequest("donor@test.com", "ValidPassword123!");
        AuthResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("sample.jwt.token.here", response.getToken());
        assertEquals("user-101", response.getId());
        assertEquals(Role.DONOR, response.getRole());
    }

    @Test
    @DisplayName("Login with invalid password throws UnauthorizedException")
    void testInvalidPasswordThrowsUnauthorized() {
        when(userRepository.findByEmail("donor@test.com")).thenReturn(Optional.of(sampleUser));
        when(passwordEncoder.matches("WrongPassword", "$2a$10$hashedPasswordHere")).thenReturn(false);

        AuthRequest request = new AuthRequest("donor@test.com", "WrongPassword");
        assertThrows(UnauthorizedException.class, () -> authService.login(request));
    }

    @Test
    @DisplayName("Registration rejects duplicate email with BadRequestException")
    void testDuplicateEmailRegistration() {
        when(userRepository.existsByEmail("donor@test.com")).thenReturn(true);

        RegisterRequest request = new RegisterRequest();
        request.setName("Duplicate User");
        request.setEmail("donor@test.com");
        request.setPassword("Password123!");
        request.setRole(Role.DONOR);

        assertThrows(BadRequestException.class, () -> authService.register(request));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("Public registration rejects ADMIN role escalation with UnauthorizedException")
    void testAdminSelfRegistrationRejected() {
        when(userRepository.existsByEmail("attacker@test.com")).thenReturn(false);

        RegisterRequest request = new RegisterRequest();
        request.setName("Escalation Attempt");
        request.setEmail("attacker@test.com");
        request.setPassword("Password123!");
        request.setRole(Role.ADMIN);

        assertThrows(UnauthorizedException.class, () -> authService.register(request));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    @DisplayName("Non-owner ADMIN account is blocked from logging in")
    void testNonOwnerAdminLoginBlocked() {
        User rogueAdmin = new User();
        rogueAdmin.setId("rogue-admin");
        rogueAdmin.setEmail("rogue@example.com");
        rogueAdmin.setRole(Role.ADMIN);
        rogueAdmin.setPasswordHash("$2a$10$hash");

        when(userRepository.findByEmail("rogue@example.com")).thenReturn(Optional.of(rogueAdmin));

        AuthRequest req = new AuthRequest("rogue@example.com", "Password123!");
        assertThrows(UnauthorizedException.class, () -> authService.login(req));
    }

    @Test
    @DisplayName("Initial password setup succeeds once, returns recovery key, and blocks repeat setup")
    void testCreatePasswordAndRecoveryReset() {
        User ownerAdmin = new User();
        ownerAdmin.setId("usr-owner-admin");
        ownerAdmin.setName("Platform Owner");
        ownerAdmin.setEmail("sathyaviji2008@gmail.com");
        ownerAdmin.setRole(Role.ADMIN);
        ownerAdmin.setVerificationStatus(VerificationStatus.VERIFIED);
        ownerAdmin.setPasswordSetupRequired(true);

        when(userRepository.findByEmail("sathyaviji2008@gmail.com")).thenReturn(Optional.of(ownerAdmin));
        when(passwordEncoder.encode(anyString())).thenReturn("$2a$10$encodedNew");
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
        when(jwtUtil.generateToken(any(User.class))).thenReturn("owner.jwt.token");

        SetupPasswordRequest setupReq = new SetupPasswordRequest();
        setupReq.setEmail("sathyaviji2008@gmail.com");
        setupReq.setNewPassword("OwnerPass123!");

        AuthResponse setupRes = authService.setupInitialPassword(setupReq);
        assertNotNull(setupRes.getRecoveryKey());
        assertTrue(setupRes.getRecoveryKey().startsWith("SB-REC-"));
        assertFalse(ownerAdmin.isPasswordSetupRequired());

        // Repeat setup must be blocked
        assertThrows(UnauthorizedException.class, () -> authService.setupInitialPassword(setupReq));

        // Forgot password reset with recovery key succeeds and rotates key
        ResetPasswordRequest resetReq = new ResetPasswordRequest();
        resetReq.setEmail("sathyaviji2008@gmail.com");
        resetReq.setResetCodeOrRecoveryKey(setupRes.getRecoveryKey());
        resetReq.setNewPassword("UpdatedPass456!");

        var resetResult = authService.resetPassword(resetReq);
        assertNotNull(resetResult.get("recoveryKey"));
        assertNotEquals(setupRes.getRecoveryKey(), resetResult.get("recoveryKey"));
    }
}
