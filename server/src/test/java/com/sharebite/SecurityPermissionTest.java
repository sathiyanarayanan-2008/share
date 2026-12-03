package com.sharebite;

import com.sharebite.dto.AvailableMissionDto;
import com.sharebite.dto.ClaimRequest;
import com.sharebite.dto.HandoverTokenResponse;
import com.sharebite.dto.HandoverVerifyRequest;
import com.sharebite.dto.PickupAssignRequest;
import java.util.List;
import com.sharebite.exception.BadRequestException;
import com.sharebite.exception.GlobalExceptionHandler;
import com.sharebite.exception.UnauthorizedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationDeniedException;
import java.util.Map;
import com.sharebite.model.*;
import com.sharebite.repository.*;
import com.sharebite.service.AuditService;
import com.sharebite.service.ClaimService;
import com.sharebite.service.NotificationService;
import com.sharebite.service.PickupService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoOperations;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SecurityPermissionTest {

    @Mock
    private MongoOperations mongoTemplate;

    @Mock
    private UserRepository userRepository;

    @Mock
    private OrganisationRepository organisationRepository;

    @Mock
    private DonationRepository donationRepository;

    @Mock
    private ClaimRepository claimRepository;

    @Mock
    private PickupRepository pickupRepository;

    @Mock
    private AuditService auditService;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private ClaimService claimService;

    @InjectMocks
    private PickupService pickupService;

    private User unverifiedNgoUser;
    private Organisation unverifiedOrg;
    private User volunteerUser;

    @BeforeEach
    void setUp() {
        unverifiedOrg = new Organisation();
        unverifiedOrg.setId("org-unverified");
        unverifiedOrg.setName("Unverified Haven");
        unverifiedOrg.setVerificationStatus(VerificationStatus.PENDING);

        unverifiedNgoUser = new User();
        unverifiedNgoUser.setId("ngo-unverified-user");
        unverifiedNgoUser.setRole(Role.NGO);
        unverifiedNgoUser.setOrganisationId("org-unverified");
        unverifiedNgoUser.setVerificationStatus(VerificationStatus.PENDING);

        volunteerUser = new User();
        volunteerUser.setId("vol-1");
        volunteerUser.setName("Alex Volunteer");
        volunteerUser.setRole(Role.VOLUNTEER);
    }

    @Test
    @DisplayName("Unverified NGO cannot claim donations (throws UnauthorizedException)")
    void testUnverifiedNgoCannotClaim() {
        when(userRepository.findById("ngo-unverified-user")).thenReturn(Optional.of(unverifiedNgoUser));
        when(organisationRepository.findById("org-unverified")).thenReturn(Optional.of(unverifiedOrg));

        ClaimRequest req = new ClaimRequest(20, true);

        UnauthorizedException exception = assertThrows(
                UnauthorizedException.class,
                () -> claimService.reserveDonation("don-any", req, "ngo-unverified-user")
        );

        assertTrue(exception.getMessage().contains("verification is pending"));
    }

    @Test
    @DisplayName("Generating single-use handover token produces valid token and hashes it")
    void testHandoverTokenGeneration() {
        Pickup pickup = new Pickup("pk-1", "clm-1", "don-1", "vol-1", "Alex");
        when(pickupRepository.findById("pk-1")).thenReturn(Optional.of(pickup));
        when(pickupRepository.save(any(Pickup.class))).thenAnswer(i -> i.getArgument(0));

        HandoverTokenResponse response = pickupService.generateHandoverToken("pk-1", "DONOR_HANDOVER", "donor-1");

        assertNotNull(response);
        assertNotNull(response.getToken());
        assertTrue(response.getToken().startsWith("SB-DONOR_HANDOVER"));
        assertNotNull(pickup.getDonorConfirmationTokenHash(), "SHA-256 hash must be stored in pickup");
        assertNotNull(pickup.getTokenExpiresAt());
    }

    @Test
    @DisplayName("Expired handover token is rejected by server")
    void testExpiredHandoverTokenRejected() {
        Pickup pickup = new Pickup("pk-1", "clm-1", "don-1", "vol-1", "Alex");
        pickup.setTokenExpiresAt(Instant.now().minus(5, ChronoUnit.MINUTES)); // expired 5 mins ago
        pickup.setDonorConfirmationTokenHash("fakehash");

        when(pickupRepository.findById("pk-1")).thenReturn(Optional.of(pickup));
        when(userRepository.findById("vol-1")).thenReturn(Optional.of(volunteerUser));

        HandoverVerifyRequest req = new HandoverVerifyRequest("SB-DONOR_HANDOVER-FAKE", "DONOR_HANDOVER", "Notes");

        assertThrows(BadRequestException.class, () ->
                pickupService.verifyHandoverToken("pk-1", req, "vol-1")
        );
    }

    @Test
    @DisplayName("Spring Security AccessDeniedException returns HTTP 403 Forbidden instead of 500")
    void testAccessDeniedMapsToForbidden() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        ResponseEntity<Map<String, Object>> accessDeniedResp =
                handler.handleAccessDenied(new AccessDeniedException("Access Denied"));
        assertEquals(HttpStatus.FORBIDDEN, accessDeniedResp.getStatusCode());
        assertEquals(403, accessDeniedResp.getBody().get("status"));

        AuthorizationDeniedException authDenied =
                new AuthorizationDeniedException("Access Denied", new AuthorizationDecision(false));
        ResponseEntity<Map<String, Object>> authDeniedResp = handler.handleAccessDenied(authDenied);
        assertEquals(HttpStatus.FORBIDDEN, authDeniedResp.getStatusCode());
        assertFalse(authDeniedResp.getBody().get("message").toString().toLowerCase().contains("internal server error"));
    }

    @Test
    @DisplayName("Available missions only include RESERVED claims without an existing pickup")
    void testGetAvailableMissionsFiltersAssignedClaims() {
        Claim openClaim = new Claim("clm-open", "don-open", "org-1", "Hope Pantry", 25, true);
        Claim takenClaim = new Claim("clm-taken", "don-taken", "org-1", "Hope Pantry", 30, true);

        Donation openDonation = new Donation();
        openDonation.setId("don-open");
        openDonation.setTitle("Sourdough Batch");
        openDonation.setStatus(DonationStatus.RESERVED);
        openDonation.setDonorId("donor-1");
        openDonation.setDonorName("Green Bakery");
        openDonation.setEstimatedServings(25);
        openDonation.setQuantity(12.0);
        openDonation.setUnit("boxes");
        openDonation.setLocation(new Location("Anna Salai, Chennai", 13.06, 80.25));

        when(claimRepository.findByStatus(ClaimStatus.RESERVED)).thenReturn(List.of(openClaim, takenClaim));
        when(pickupRepository.findByClaimId("clm-open")).thenReturn(Optional.empty());
        when(pickupRepository.findByClaimId("clm-taken")).thenReturn(Optional.of(new Pickup()));
        when(donationRepository.findById("don-open")).thenReturn(Optional.of(openDonation));

        Organisation org = new Organisation();
        org.setId("org-1");
        org.setAddress("T. Nagar, Chennai");
        when(organisationRepository.findById("org-1")).thenReturn(Optional.of(org));

        List<AvailableMissionDto> missions = pickupService.getAvailableMissions();

        assertEquals(1, missions.size());
        assertEquals("clm-open", missions.get(0).getClaimId());
        assertEquals("Sourdough Batch", missions.get(0).getDonationTitle());
        assertEquals("T. Nagar, Chennai", missions.get(0).getNgoAddress());
    }

    @Test
    @DisplayName("NGO can dispatch a volunteer for its own claim, but cannot dispatch for another NGO claim")
    void testNgoDispatchVolunteerAuthorization() {
        Claim myClaim = new Claim("clm-1", "don-1", "org-verified", "Hope Pantry", 20, true);
        User ngoActor = new User();
        ngoActor.setId("ngo-usr-1");
        ngoActor.setName("Maya Coordinator");
        ngoActor.setRole(Role.NGO);
        ngoActor.setOrganisationId("org-verified");

        Donation donation = new Donation();
        donation.setId("don-1");
        donation.setTitle("Hot Rice Meals");
        donation.setDonorId("donor-1");
        donation.setStatus(DonationStatus.RESERVED);
        donation.setLocation(new Location("Chennai Central", 13.08, 80.27));

        when(claimRepository.findById("clm-1")).thenReturn(Optional.of(myClaim));
        when(userRepository.findById("ngo-usr-1")).thenReturn(Optional.of(ngoActor));
        when(userRepository.findById("vol-1")).thenReturn(Optional.of(volunteerUser));
        when(donationRepository.findById("don-1")).thenReturn(Optional.of(donation));
        when(pickupRepository.findByClaimId("clm-1")).thenReturn(Optional.empty());
        when(pickupRepository.save(any(Pickup.class))).thenAnswer(i -> {
            Pickup p = i.getArgument(0);
            p.setId("pk-new");
            return p;
        });

        Pickup assigned = pickupService.assignVolunteer(
                "clm-1",
                new PickupAssignRequest("Dispatched by NGO", "vol-1"),
                "ngo-usr-1"
        );
        assertEquals("vol-1", assigned.getVolunteerId());
        assertEquals(PickupStatus.ASSIGNED, assigned.getStatus());

        Claim otherClaim = new Claim("clm-other", "don-1", "org-other", "Other Org", 20, true);
        when(claimRepository.findById("clm-other")).thenReturn(Optional.of(otherClaim));
        assertThrows(UnauthorizedException.class, () ->
                pickupService.assignVolunteer("clm-other", new PickupAssignRequest("Dispatch", "vol-1"), "ngo-usr-1")
        );
    }
}
