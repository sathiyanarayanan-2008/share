package com.sharebite.service;

import com.sharebite.config.JwtUtil;
import com.sharebite.dto.AuthRequest;
import com.sharebite.dto.AuthResponse;
import com.sharebite.dto.ForgotPasswordRequest;
import com.sharebite.dto.RegisterRequest;
import com.sharebite.dto.ResetPasswordRequest;
import com.sharebite.dto.SetupPasswordRequest;
import com.sharebite.exception.BadRequestException;
import com.sharebite.exception.ResourceNotFoundException;
import com.sharebite.exception.UnauthorizedException;
import com.sharebite.model.*;
import com.sharebite.repository.OrganisationRepository;
import com.sharebite.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.Map;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final OrganisationRepository organisationRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuditService auditService;

    @Value("${sharebite.admin.email:sathyaviji2008@gmail.com}")
    private String adminEmail = "sathyaviji2008@gmail.com";

    @Value("${spring.mail.username:}")
    private String mailUsername = "";

    @Autowired(required = false)
    private JavaMailSender mailSender;

    public AuthService(UserRepository userRepository,
                       OrganisationRepository organisationRepository,
                       PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil,
                       AuditService auditService) {
        this.userRepository = userRepository;
        this.organisationRepository = organisationRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.auditService = auditService;
    }

    public AuthResponse login(AuthRequest request) {
        User user = userRepository.findByEmail(request.getEmail().trim().toLowerCase())
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (user.getRole() == Role.ADMIN && adminEmail != null && !adminEmail.isBlank()
                && !user.getEmail().equalsIgnoreCase(adminEmail.trim())) {
            throw new UnauthorizedException("Admin access is restricted exclusively to the platform owner account.");
        }

        if (user.isPasswordSetupRequired() || user.getPasswordHash() == null || user.getPasswordHash().isBlank()) {
            throw new UnauthorizedException("PASSWORD_SETUP_REQUIRED: Please create your password first using 'Create Password'.");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }

        String orgName = resolveOrgName(user.getOrganisationId());
        String token = jwtUtil.generateToken(user);
        auditService.logEvent(user.getId(), user.getName(), user.getRole().name(),
                "USER", user.getId(), "LOGIN", "User logged in successfully");

        return new AuthResponse(token, user.getId(), user.getName(), user.getEmail(),
                user.getRole(), user.getVerificationStatus(), user.getPhone(), user.getOrganisationId(), orgName);
    }

    public AuthResponse register(RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new BadRequestException("An account with email " + email + " already exists");
        }

        if (request.getRole() == null || request.getRole() == Role.ADMIN) {
            throw new UnauthorizedException("Public registration is restricted to DONOR, NGO, and VOLUNTEER roles");
        }

        String orgId = null;
        String orgName = null;
        VerificationStatus verificationStatus = VerificationStatus.PENDING;

        // If registering as NGO or with organisation details
        if (request.getOrganisationName() != null && !request.getOrganisationName().isBlank()) {
            Organisation org = new Organisation();
            org.setName(request.getOrganisationName());
            org.setType(request.getOrganisationType() != null ? request.getOrganisationType() : "COMMUNITY_KITCHEN");
            org.setAddress(request.getAddress());
            Double lat = request.getLatitude() != null ? request.getLatitude() : 40.7128;
            Double lng = request.getLongitude() != null ? request.getLongitude() : -74.0060;
            org.setGeoCoordinates(new GeoCoordinates(lat, lng));
            org.setCapacity(request.getCapacity() != null ? request.getCapacity() : 100);
            org.setContactPerson(request.getName());
            org.setContactEmail(email);
            org.setContactPhone(request.getPhone());
            org.setRegistrationNumber(request.getRegistrationNumber());
            org.setVerificationStatus(VerificationStatus.PENDING);

            Organisation savedOrg = organisationRepository.save(org);
            orgId = savedOrg.getId();
            orgName = savedOrg.getName();
        } else if (request.getRole() == Role.DONOR || request.getRole() == Role.VOLUNTEER) {
            // Self-registered donors and volunteers are verified for basic participation
            verificationStatus = VerificationStatus.VERIFIED;
        }

        User user = new User();
        user.setName(request.getName());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setPasswordSetupRequired(false);
        String recoveryKey = generateRecoveryKey();
        user.setRecoveryKeyHash(hashSecret(recoveryKey));
        user.setRole(request.getRole());
        user.setPhone(request.getPhone());
        user.setVerificationStatus(verificationStatus);
        user.setOrganisationId(orgId);

        User savedUser = userRepository.save(user);

        String token = jwtUtil.generateToken(savedUser);
        auditService.logEvent(savedUser.getId(), savedUser.getName(), savedUser.getRole().name(),
                "USER", savedUser.getId(), "REGISTER", "New user registered with role " + savedUser.getRole());

        AuthResponse response = new AuthResponse(token, savedUser.getId(), savedUser.getName(), savedUser.getEmail(),
                savedUser.getRole(), savedUser.getVerificationStatus(), savedUser.getPhone(), savedUser.getOrganisationId(), orgName);
        response.setRecoveryKey(recoveryKey);
        return response;
    }

    public AuthResponse setupInitialPassword(SetupPasswordRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UnauthorizedException("No pending account found for password setup."));

        if (!user.isPasswordSetupRequired() && user.getPasswordHash() != null && !user.getPasswordHash().isBlank()) {
            throw new UnauthorizedException("Password is already configured. Please use Sign In or Forgot Password.");
        }

        if (user.getRole() == Role.ADMIN && adminEmail != null && !adminEmail.isBlank()
                && !user.getEmail().equalsIgnoreCase(adminEmail.trim())) {
            throw new UnauthorizedException("Admin access is restricted exclusively to the platform owner account.");
        }

        String recoveryKey = generateRecoveryKey();
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setPasswordSetupRequired(false);
        user.setRecoveryKeyHash(hashSecret(recoveryKey));
        user.setResetTokenHash(null);
        user.setResetTokenExpiresAt(null);
        User savedUser = userRepository.save(user);

        String token = jwtUtil.generateToken(savedUser);
        String orgName = resolveOrgName(savedUser.getOrganisationId());

        auditService.logEvent(savedUser.getId(), savedUser.getName(), savedUser.getRole().name(),
                "USER", savedUser.getId(), "PASSWORD_CREATED", "Initial account password created");

        AuthResponse response = new AuthResponse(token, savedUser.getId(), savedUser.getName(), savedUser.getEmail(),
                savedUser.getRole(), savedUser.getVerificationStatus(), savedUser.getPhone(), savedUser.getOrganisationId(), orgName);
        response.setRecoveryKey(recoveryKey);
        return response;
    }

    public Map<String, Object> initiateForgotPassword(ForgotPasswordRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        boolean emailDeliveryConfigured = mailSender != null && mailUsername != null && !mailUsername.isBlank();

        userRepository.findByEmail(email).ifPresent(user -> {
            if (emailDeliveryConfigured) {
                String otp = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
                user.setResetTokenHash(hashSecret(otp));
                user.setResetTokenExpiresAt(Instant.now().plus(15, ChronoUnit.MINUTES));
                userRepository.save(user);

                try {
                    SimpleMailMessage message = new SimpleMailMessage();
                    message.setFrom(mailUsername);
                    message.setTo(user.getEmail());
                    message.setSubject("ShareBite Password Reset Code");
                    message.setText("Your ShareBite password reset verification code is: " + otp
                            + "\n\nThis code expires in 15 minutes. If you did not request this reset, ignore this email.");
                    mailSender.send(message);
                } catch (Exception ex) {
                    log.warn("Failed to deliver reset email via SMTP: {}", ex.getMessage());
                }
            }
        });

        String msg = emailDeliveryConfigured
                ? "If an account exists for that email, a 6-digit reset code has been sent. You may also reset using your saved Recovery Key."
                : "Email SMTP is not configured on this server. Enter your saved Recovery Key (SB-REC-...) below to reset your password.";

        return Map.of(
                "message", msg,
                "emailSent", emailDeliveryConfigured
        );
    }

    public Map<String, Object> resetPassword(ResetPasswordRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        String suppliedCode = request.getResetCodeOrRecoveryKey().trim();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UnauthorizedException("Invalid email, reset code, or recovery key"));

        if (user.getRole() == Role.ADMIN && adminEmail != null && !adminEmail.isBlank()
                && !user.getEmail().equalsIgnoreCase(adminEmail.trim())) {
            throw new UnauthorizedException("Admin access is restricted exclusively to the platform owner account.");
        }

        String suppliedHash = hashSecret(suppliedCode);
        boolean validEmailOtp = user.getResetTokenHash() != null
                && user.getResetTokenExpiresAt() != null
                && Instant.now().isBefore(user.getResetTokenExpiresAt())
                && user.getResetTokenHash().equals(suppliedHash);

        boolean validRecoveryKey = user.getRecoveryKeyHash() != null
                && user.getRecoveryKeyHash().equals(suppliedHash);

        if (!validEmailOtp && !validRecoveryKey) {
            throw new UnauthorizedException("Invalid or expired reset code / recovery key");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setPasswordSetupRequired(false);
        user.setResetTokenHash(null);
        user.setResetTokenExpiresAt(null);

        String newRecoveryKey = null;
        if (validRecoveryKey || user.getRecoveryKeyHash() == null) {
            newRecoveryKey = generateRecoveryKey();
            user.setRecoveryKeyHash(hashSecret(newRecoveryKey));
        }

        userRepository.save(user);
        auditService.logEvent(user.getId(), user.getName(), user.getRole().name(),
                "USER", user.getId(), "PASSWORD_RESET", "Password was reset via verified recovery credential");

        if (newRecoveryKey != null) {
            return Map.of(
                    "message", "Password updated successfully. Save your new rotated Recovery Key securely.",
                    "recoveryKey", newRecoveryKey
            );
        }
        return Map.of("message", "Password updated successfully. You can now sign in with your new password.");
    }

    public boolean isPasswordSetupRequired(String email) {
        if (email == null || email.isBlank()) return false;
        return userRepository.findByEmail(email.trim().toLowerCase())
                .map(u -> u.isPasswordSetupRequired() || u.getPasswordHash() == null || u.getPasswordHash().isBlank())
                .orElse(false);
    }

    private String resolveOrgName(String organisationId) {
        if (organisationId == null) return null;
        return organisationRepository.findById(organisationId)
                .map(Organisation::getName)
                .orElse(null);
    }

    private String generateRecoveryKey() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        StringBuilder sb = new StringBuilder("SB-REC-");
        for (int i = 0; i < 12; i++) {
            if (i > 0 && i % 4 == 0) sb.append('-');
            sb.append(chars.charAt(SECURE_RANDOM.nextInt(chars.length())));
        }
        return sb.toString();
    }

    private String hashSecret(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encoded = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(encoded);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    public User getById(String id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }
}
