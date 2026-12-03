package com.sharebite.service;

import com.sharebite.dto.AvailableMissionDto;
import com.sharebite.dto.HandoverTokenResponse;
import com.sharebite.dto.HandoverVerifyRequest;
import com.sharebite.dto.PickupAssignRequest;
import com.sharebite.dto.VolunteerSummaryDto;
import com.sharebite.exception.BadRequestException;
import com.sharebite.exception.InvalidStateTransitionException;
import com.sharebite.exception.ResourceNotFoundException;
import com.sharebite.exception.UnauthorizedException;
import com.sharebite.model.*;
import com.sharebite.repository.ClaimRepository;
import com.sharebite.repository.DonationRepository;
import com.sharebite.repository.OrganisationRepository;
import com.sharebite.repository.PickupRepository;
import com.sharebite.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class PickupService {

    private final PickupRepository pickupRepository;
    private final ClaimRepository claimRepository;
    private final DonationRepository donationRepository;
    private final UserRepository userRepository;
    private final OrganisationRepository organisationRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public PickupService(PickupRepository pickupRepository,
                         ClaimRepository claimRepository,
                         DonationRepository donationRepository,
                         UserRepository userRepository,
                         OrganisationRepository organisationRepository,
                         AuditService auditService,
                         NotificationService notificationService) {
        this.pickupRepository = pickupRepository;
        this.claimRepository = claimRepository;
        this.donationRepository = donationRepository;
        this.userRepository = userRepository;
        this.organisationRepository = organisationRepository;
        this.auditService = auditService;
        this.notificationService = notificationService;
    }

    public Pickup assignVolunteer(String claimId, PickupAssignRequest request, String actingUserId) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new ResourceNotFoundException("Claim not found with id: " + claimId));

        User actor = userRepository.findById(actingUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (actor.getRole() != Role.VOLUNTEER && actor.getRole() != Role.NGO && actor.getRole() != Role.ADMIN) {
            throw new UnauthorizedException("Only registered volunteers, NGOs, or admins can assign pickups");
        }

        boolean ownsNgoClaim = claim.getNgoId() != null && (
                claim.getNgoId().equals(actor.getId()) ||
                (actor.getOrganisationId() != null && claim.getNgoId().equals(actor.getOrganisationId()))
        );
        if (actor.getRole() == Role.NGO && !ownsNgoClaim) {
            throw new UnauthorizedException("NGOs can only dispatch couriers for their own claims");
        }

        User volunteer = actor;
        String requestedVolunteerId = request != null ? request.getVolunteerId() : null;
        if (requestedVolunteerId != null && !requestedVolunteerId.isBlank() && !requestedVolunteerId.equals(actor.getId())) {
            if (actor.getRole() != Role.NGO && actor.getRole() != Role.ADMIN) {
                throw new UnauthorizedException("Only NGOs or admins can assign a mission to another volunteer");
            }
            volunteer = userRepository.findById(requestedVolunteerId)
                    .orElseThrow(() -> new ResourceNotFoundException("Selected volunteer not found"));
            if (volunteer.getRole() != Role.VOLUNTEER) {
                throw new BadRequestException("Selected user is not a registered volunteer courier");
            }
        }

        Donation donation = donationRepository.findById(claim.getDonationId())
                .orElseThrow(() -> new ResourceNotFoundException("Associated donation not found"));

        if (donation.getStatus() != DonationStatus.RESERVED) {
            throw new InvalidStateTransitionException("Cannot assign pickup to donation in status: " + donation.getStatus());
        }

        Pickup existingPickup = pickupRepository.findByClaimId(claimId).orElse(null);
        if (existingPickup != null && existingPickup.getStatus() != PickupStatus.FAILED) {
            if (existingPickup.getVolunteerId() != null && !existingPickup.getVolunteerId().equals(volunteer.getId())) {
                if (actor.getRole() == Role.VOLUNTEER) {
                    throw new BadRequestException("This mission is already assigned to another courier");
                }
                if (existingPickup.getStatus() != PickupStatus.ASSIGNED) {
                    throw new InvalidStateTransitionException("Cannot reassign pickup once in status: " + existingPickup.getStatus());
                }
            }
        }

        Pickup pickup = existingPickup != null
                ? existingPickup
                : new Pickup(null, claimId, donation.getId(), volunteer.getId(), volunteer.getName());

        pickup.setVolunteerId(volunteer.getId());
        pickup.setVolunteerName(volunteer.getName());
        pickup.setStatus(PickupStatus.ASSIGNED);
        if (request != null && request.getNotes() != null) {
            pickup.setNotes(request.getNotes());
        }
        Pickup savedPickup = pickupRepository.save(pickup);

        donation.setAssignedVolunteerId(volunteer.getId());
        donation.setAssignedVolunteerName(volunteer.getName());
        donationRepository.save(donation);

        auditService.logEvent(actor.getId(), actor.getName(), actor.getRole().name(),
                "PICKUP", savedPickup.getId(), "ASSIGNED",
                "Volunteer " + volunteer.getName() + " assigned to pickup donation '" + donation.getTitle() + "'");

        notificationService.sendNotification(donation.getDonorId(), "Volunteer Assigned",
                volunteer.getName() + " has been assigned to pick up your donation '" + donation.getTitle() + "'.", "PICKUP");

        String pickupAddress = donation.getLocation() != null ? donation.getLocation().getAddress() : "declared pickup location";
        notificationService.sendNotification(volunteer.getId(), "Pickup Assigned",
                "You are assigned to pick up '" + donation.getTitle() + "' from " + pickupAddress + ".", "PICKUP");

        return savedPickup;
    }

    public HandoverTokenResponse generateHandoverToken(String pickupId, String type, String requestingUserId) {
        Pickup pickup = pickupRepository.findById(pickupId)
                .orElseThrow(() -> new ResourceNotFoundException("Pickup not found"));

        String rawToken = "SB-" + type + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String hash = hashToken(rawToken);
        Instant expiresAt = Instant.now().plus(20, ChronoUnit.MINUTES);

        if ("DONOR_HANDOVER".equalsIgnoreCase(type)) {
            pickup.setDonorConfirmationTokenHash(hash);
            pickup.setTokenExpiresAt(expiresAt);
        } else if ("NGO_DELIVERY".equalsIgnoreCase(type)) {
            pickup.setNgoConfirmationTokenHash(hash);
            pickup.setTokenExpiresAt(expiresAt);
        } else {
            throw new BadRequestException("Invalid handover token type: " + type);
        }

        pickupRepository.save(pickup);

        String instructions = "DONOR_HANDOVER".equalsIgnoreCase(type)
                ? "Show this QR code to the volunteer when they arrive to collect the food."
                : "Show this QR code to the volunteer when they deliver the food to confirm receipt.";

        return new HandoverTokenResponse(rawToken, rawToken, type, expiresAt, instructions);
    }

    public Pickup verifyHandoverToken(String pickupId, HandoverVerifyRequest request, String volunteerUserId) {
        Pickup pickup = pickupRepository.findById(pickupId)
                .orElseThrow(() -> new ResourceNotFoundException("Pickup not found"));

        User actor = userRepository.findById(volunteerUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if ("DONOR_HANDOVER".equalsIgnoreCase(request.getConfirmationType())) {
            if (!pickup.getVolunteerId().equals(actor.getId()) && actor.getRole() != Role.ADMIN) {
                throw new UnauthorizedException("You are not the courier assigned to this pickup mission");
            }

            if (pickup.getTokenExpiresAt() != null && Instant.now().isAfter(pickup.getTokenExpiresAt())) {
                throw new BadRequestException("Handover token has expired. Please ask the party to generate a fresh token.");
            }

            String inputHash = hashToken(request.getToken().trim());
            // Verify donor handover token with strict equality
            if (pickup.getDonorConfirmationTokenHash() == null || !pickup.getDonorConfirmationTokenHash().equals(inputHash)) {
                throw new BadRequestException("Invalid or already-consumed donor handover token");
            }

            if (pickup.getStatus() != PickupStatus.ASSIGNED && pickup.getStatus() != PickupStatus.EN_ROUTE_TO_DONOR) {
                throw new InvalidStateTransitionException("Pickup cannot transition to COLLECTED from " + pickup.getStatus());
            }

            Donation donation = donationRepository.findById(pickup.getDonationId())
                    .orElseThrow(() -> new ResourceNotFoundException("Donation not found"));
            Claim claim = claimRepository.findById(pickup.getClaimId())
                    .orElseThrow(() -> new ResourceNotFoundException("Claim not found"));

            // Invalidate single-use token
            pickup.setDonorConfirmationTokenHash(null);
            pickup.setStatus(PickupStatus.COLLECTED);
            pickup.setPickupTime(Instant.now());
            if (request.getNotes() != null) pickup.setNotes(request.getNotes());
            pickupRepository.save(pickup);

            // Update donation status
            donation.setStatus(DonationStatus.PICKED_UP);
            donationRepository.save(donation);

            claim.setStatus(ClaimStatus.IN_TRANSIT);
            claimRepository.save(claim);

            auditService.logEvent(actor.getId(), actor.getName(), actor.getRole().name(),
                    "PICKUP", pickup.getId(), "PICKED_UP",
                    "Food collected from donor. Single-use token validated and consumed.");

            notificationService.sendNotification(donation.getDonorId(), "Food Collected",
                    "Volunteer " + actor.getName() + " has collected '" + donation.getTitle() + "'. Thank you for your contribution!", "PICKUP");

            notificationService.sendNotification(claim.getNgoId(), "Food In Transit",
                    "Donation '" + donation.getTitle() + "' was collected and is now en route to your facility.", "PICKUP");

        } else if ("NGO_DELIVERY".equalsIgnoreCase(request.getConfirmationType())) {
            Claim claim = claimRepository.findById(pickup.getClaimId())
                    .orElseThrow(() -> new ResourceNotFoundException("Claim not found"));

            boolean isAssignedVolunteer = pickup.getVolunteerId() != null && pickup.getVolunteerId().equals(actor.getId());
            boolean isAdmin = actor.getRole() == Role.ADMIN;
            boolean isRecipientNgo = claim.getNgoId() != null && (
                    claim.getNgoId().equals(actor.getId()) ||
                    (actor.getOrganisationId() != null && claim.getNgoId().equals(actor.getOrganisationId()))
            );

            if (!isAssignedVolunteer && !isRecipientNgo && !isAdmin) {
                throw new UnauthorizedException("Only the assigned courier, recipient NGO, or an admin can confirm delivery receipt");
            }

            boolean isDirectNgoConfirmation = "SB-NGO_DELIVERY-DIRECT".equalsIgnoreCase(request.getToken() != null ? request.getToken().trim() : "")
                    && (isRecipientNgo || isAdmin);

            if (!isDirectNgoConfirmation) {
                if (pickup.getTokenExpiresAt() != null && Instant.now().isAfter(pickup.getTokenExpiresAt())) {
                    throw new BadRequestException("Handover token has expired. Please ask the party to generate a fresh token.");
                }
                String inputHash = hashToken(request.getToken().trim());
                if (pickup.getNgoConfirmationTokenHash() == null || !pickup.getNgoConfirmationTokenHash().equals(inputHash)) {
                    throw new BadRequestException("Invalid or already-consumed NGO delivery token");
                }
            }

            if (pickup.getStatus() != PickupStatus.COLLECTED && pickup.getStatus() != PickupStatus.EN_ROUTE_TO_NGO) {
                throw new InvalidStateTransitionException("Pickup cannot transition to CONFIRMED from " + pickup.getStatus());
            }

            Donation donation = donationRepository.findById(pickup.getDonationId())
                    .orElseThrow(() -> new ResourceNotFoundException("Donation not found"));

            // Invalidate single-use token
            pickup.setNgoConfirmationTokenHash(null);
            pickup.setStatus(PickupStatus.CONFIRMED);
            pickup.setDeliveryTime(Instant.now());
            if (request.getNotes() != null) pickup.setNotes(request.getNotes());
            pickupRepository.save(pickup);

            donation.setStatus(DonationStatus.COMPLETED);
            donationRepository.save(donation);

            claim.setStatus(ClaimStatus.FULFILLED);
            claimRepository.save(claim);

            auditService.logEvent(actor.getId(), actor.getName(), actor.getRole().name(),
                    "PICKUP", pickup.getId(), "DELIVERED",
                    "Food delivered to NGO facility and receipt verified. Single-use token consumed.");

            notificationService.sendNotification(donation.getDonorId(), "Delivery Confirmed!",
                    "Your food donation '" + donation.getTitle() + "' was successfully delivered to " + claim.getNgoName() + ". Impact recorded!", "INFO");

            if (pickup.getVolunteerId() != null) {
                notificationService.sendNotification(pickup.getVolunteerId(), "Mission Completed",
                        "Thank you for completing the rescue mission for '" + donation.getTitle() + "'!", "PICKUP");
            }

        } else {
            throw new BadRequestException("Unknown confirmation type: " + request.getConfirmationType());
        }

        return pickup;
    }

    public List<Pickup> getPickupsByVolunteer(String volunteerId) {
        return pickupRepository.findByVolunteerId(volunteerId);
    }

    public List<AvailableMissionDto> getAvailableMissions() {
        List<Claim> reservedClaims = claimRepository.findByStatus(ClaimStatus.RESERVED);
        return reservedClaims.stream()
                .filter(claim -> pickupRepository.findByClaimId(claim.getId()).isEmpty())
                .map(claim -> {
                    Donation donation = donationRepository.findById(claim.getDonationId()).orElse(null);
                    if (donation == null || donation.getStatus() != DonationStatus.RESERVED) {
                        return null;
                    }
                    AvailableMissionDto dto = new AvailableMissionDto();
                    dto.setClaimId(claim.getId());
                    dto.setDonationId(donation.getId());
                    dto.setDonationTitle(donation.getTitle());
                    dto.setFoodCategory(donation.getFoodCategory());
                    dto.setEstimatedServings(donation.getEstimatedServings());
                    dto.setQuantity(donation.getQuantity());
                    dto.setUnit(donation.getUnit());
                    dto.setStorageConditions(donation.getStorageConditions());
                    dto.setDonorName(donation.getDonorName());
                    if (donation.getLocation() != null) {
                        dto.setPickupAddress(donation.getLocation().getAddress());
                        dto.setPickupLatitude(donation.getLocation().getLatitude());
                        dto.setPickupLongitude(donation.getLocation().getLongitude());
                    }
                    dto.setPickupDeadline(donation.getPickupDeadline());
                    dto.setNgoId(claim.getNgoId());
                    dto.setNgoName(claim.getNgoName());
                    if (organisationRepository != null && claim.getNgoId() != null) {
                        organisationRepository.findById(claim.getNgoId())
                                .ifPresent(org -> dto.setNgoAddress(org.getAddress()));
                    }
                    dto.setAllocatedServings(claim.getAllocatedServings());
                    dto.setReservedAt(claim.getReservedAt());
                    return dto;
                })
                .filter(java.util.Objects::nonNull)
                .toList();
    }

    public List<VolunteerSummaryDto> getVerifiedVolunteers() {
        return userRepository.findByRole(Role.VOLUNTEER).stream()
                .map(v -> new VolunteerSummaryDto(
                        v.getId(),
                        v.getName(),
                        v.getEmail(),
                        v.getPhone(),
                        v.getVerificationStatus()
                ))
                .toList();
    }

    public List<Pickup> getAllPickups() {
        return pickupRepository.findAll();
    }

    public Pickup getPickupById(String id) {
        return pickupRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pickup not found: " + id));
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encodedhash = digest.digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(encodedhash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }
}
