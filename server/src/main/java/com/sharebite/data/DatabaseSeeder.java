package com.sharebite.data;

import com.sharebite.model.*;
import com.sharebite.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
public class DatabaseSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseSeeder.class);

    private final UserRepository userRepository;
    private final OrganisationRepository organisationRepository;
    private final DonationRepository donationRepository;
    private final ClaimRepository claimRepository;
    private final PickupRepository pickupRepository;
    private final AuditEventRepository auditEventRepository;
    private final ReportRepository reportRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${sharebite.seed-demo-data:true}")
    private boolean seedDemoData;

    @Value("${sharebite.demo.password:Password123!}")
    private String demoPassword;

    @Value("${sharebite.admin.email:sathyaviji2008@gmail.com}")
    private String adminEmail;

    @Value("${sharebite.admin.seed-password:}")
    private String adminSeedPassword;

    public DatabaseSeeder(UserRepository userRepository,
                          OrganisationRepository organisationRepository,
                          DonationRepository donationRepository,
                          ClaimRepository claimRepository,
                          PickupRepository pickupRepository,
                          AuditEventRepository auditEventRepository,
                          ReportRepository reportRepository,
                          PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.organisationRepository = organisationRepository;
        this.donationRepository = donationRepository;
        this.claimRepository = claimRepository;
        this.pickupRepository = pickupRepository;
        this.auditEventRepository = auditEventRepository;
        this.reportRepository = reportRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (!seedDemoData) {
            log.info("Demo data seeding is disabled.");
            return;
        }

        User ownerAdmin = reconcileOwnerAdminAccount();

        if (userRepository.count() > 1 || (userRepository.count() == 1 && ownerAdmin == null)) {
            if (!donationRepository.existsById("don-7")) {
                log.info("Adding Chennai development fallback demo seed data...");
                seedChennaiLocations();
            }
            log.info("Database already seeded. Owner admin access reconciled.");
            return;
        }

        log.info("Seeding clearly labelled fictional demo data for ShareBite...");
        String encodedPassword = passwordEncoder.encode(demoPassword);

        // 1. Create Organisations
        Organisation hopePantry = new Organisation(
                "org-hope-pantry",
                "Hope Community Food Pantry",
                "FOOD_BANK",
                "142 Delancey St, New York, NY 10002",
                new GeoCoordinates(40.7182, -73.9877),
                VerificationStatus.VERIFIED,
                150,
                "Elena Rostova",
                "+1-212-555-0141",
                "ngo@sharebite.demo",
                "EIN-84-9923841"
        );
        organisationRepository.save(hopePantry);

        Organisation havenShelter = new Organisation(
                "org-haven-shelter",
                "Downtown Haven Community Shelter",
                "SHELTER",
                "280 Broadway, New York, NY 10007",
                new GeoCoordinates(40.7145, -74.0064),
                VerificationStatus.PENDING, // Demonstrates pending verification flow
                80,
                "Marcus Vance",
                "+1-212-555-0188",
                "shelter@sharebite.demo",
                "EIN-47-1193822"
        );
        organisationRepository.save(havenShelter);

        Organisation stJudeHub = new Organisation(
                "org-st-jude",
                "St. Jude Kitchen & Outreach",
                "COMMUNITY_KITCHEN",
                "345 E 12th St, New York, NY 10003",
                new GeoCoordinates(40.7305, -73.9842),
                VerificationStatus.VERIFIED,
                220,
                "Sister Beatrice",
                "+1-212-555-0199",
                "stjude@sharebite.demo",
                "EIN-13-8829104"
        );
        organisationRepository.save(stJudeHub);

        // Chennai Verified NGO Hub (Supports Chennai development & location verification)
        Organisation annapoornaTrust = new Organisation(
                "org-annapoorna-chennai",
                "Annapoorna Food Rescue Trust",
                "FOOD_BANK",
                "4th Avenue, Anna Nagar, Chennai, Tamil Nadu 600040",
                new GeoCoordinates(13.0850, 80.2101),
                VerificationStatus.VERIFIED,
                200,
                "Dr. Sundaram Raman",
                "+91-44-2621-0199",
                "annapoorna@sharebite.demo",
                "NGO-TN-CH-48921"
        );
        organisationRepository.save(annapoornaTrust);

        // 2. Owner Admin already reconciled at startup
        User adminUser = ownerAdmin;

        User donorUser = new User(
                "usr-donor-1", "GreenBite Gourmet Catering", "donor@sharebite.demo",
                encodedPassword, Role.DONOR, "+1-212-555-0110", VerificationStatus.VERIFIED
        );
        donorUser.setOrganisationId("org-greenbite-catering");
        userRepository.save(donorUser);

        User bakerUser = new User(
                "usr-donor-2", "Artisan Crust Bakery", "baker@sharebite.demo",
                encodedPassword, Role.DONOR, "+1-212-555-0112", VerificationStatus.VERIFIED
        );
        userRepository.save(bakerUser);

        User ngoUser = new User(
                "usr-ngo-1", "Elena Rostova (Hope Pantry)", "ngo@sharebite.demo",
                encodedPassword, Role.NGO, "+1-212-555-0141", VerificationStatus.VERIFIED
        );
        ngoUser.setOrganisationId(hopePantry.getId());
        userRepository.save(ngoUser);

        User pendingNgoUser = new User(
                "usr-ngo-2", "Marcus Vance (Downtown Shelter)", "shelter@sharebite.demo",
                encodedPassword, Role.NGO, "+1-212-555-0188", VerificationStatus.PENDING
        );
        pendingNgoUser.setOrganisationId(havenShelter.getId());
        userRepository.save(pendingNgoUser);

        User volunteerUser = new User(
                "usr-vol-1", "Alex Rivera (Rapid Courier)", "volunteer@sharebite.demo",
                encodedPassword, Role.VOLUNTEER, "+1-212-555-0177", VerificationStatus.VERIFIED
        );
        userRepository.save(volunteerUser);

        // 3. Create Sample Donations across full lifecycle
        Instant now = Instant.now();

        // 3a. AVAILABLE 1 - Cooked Meals
        Donation don1 = new Donation(
                "don-1",
                donorUser.getId(),
                donorUser.getName(),
                "Mediterranean Quinoa Bowls & Roasted Herb Chicken",
                FoodCategory.COOKED_MEALS,
                30.0,
                "portions",
                30,
                now.minus(1, ChronoUnit.HOURS),
                "Kept in insulated hot transport bags (>63°C). Contains garlic, onion. Allergen disclosure: Gluten-free, Nut-free.",
                now,
                now.plus(3, ChronoUnit.HOURS),
                StorageCondition.HOT_HELD,
                new Location("55 Wall Street, New York, NY 10005", 40.7068, -74.0090)
        );
        donationRepository.save(don1);

        // 3b. AVAILABLE 2 - Bakery Surplus
        Donation don2 = new Donation(
                "don-2",
                bakerUser.getId(),
                bakerUser.getName(),
                "Fresh Sourdough Boules, Baguettes & Croissants",
                FoodCategory.BAKERY,
                45.0,
                "pieces",
                45,
                now.minus(3, ChronoUnit.HOURS),
                "Baked fresh this morning. Stored at room temperature in food-grade kraft bags. Contains wheat and butter.",
                now,
                now.plus(6, ChronoUnit.HOURS),
                StorageCondition.AMBIENT_DRY,
                new Location("182 Lafayette St, New York, NY 10013", 40.7208, -73.9982)
        );
        donationRepository.save(don2);

        // 3c. AVAILABLE 3 - Produce Crates
        Donation don3 = new Donation(
                "don-3",
                donorUser.getId(),
                donorUser.getName(),
                "Organic Crisp Greens, Tomatoes & Citrus Crates",
                FoodCategory.PRODUCE,
                28.0,
                "kg",
                55,
                now.minus(4, ChronoUnit.HOURS),
                "Inspected, whole intact produce stored in chilled containers. Wash prior to service.",
                now,
                now.plus(10, ChronoUnit.HOURS),
                StorageCondition.REFRIGERATED,
                new Location("450 W 33rd St, New York, NY 10001", 40.7533, -73.9998)
        );
        donationRepository.save(don3);

        // 3d. RESERVED 1 - Claimed by Hope Pantry, awaiting volunteer assignment
        Donation don4 = new Donation(
                "don-4",
                donorUser.getId(),
                donorUser.getName(),
                "Executive Bento Boxes & Steamed Rice",
                FoodCategory.COOKED_MEALS,
                25.0,
                "boxes",
                25,
                now.minus(2, ChronoUnit.HOURS),
                "Chilled rapidly following banquet service. Requires refrigerated transport (<4°C).",
                now,
                now.plus(4, ChronoUnit.HOURS),
                StorageCondition.REFRIGERATED,
                new Location("75 Rockefeller Plaza, New York, NY 10019", 40.7587, -73.9787)
        );
        don4.setStatus(DonationStatus.RESERVED);
        don4.setClaimedByNgoId(hopePantry.getId());
        don4.setClaimedByNgoName(hopePantry.getName());
        donationRepository.save(don4);

        Claim claim4 = new Claim("clm-4", don4.getId(), hopePantry.getId(), hopePantry.getName(), 25, true);
        claimRepository.save(claim4);

        // 3e. PICKED_UP 1 - In transit with Alex Rivera
        Donation don5 = new Donation(
                "don-5",
                bakerUser.getId(),
                bakerUser.getName(),
                "Greek Yogurt Cups & Whole Fruit Parfaits",
                FoodCategory.DAIRY,
                50.0,
                "portions",
                50,
                now.minus(2, ChronoUnit.HOURS),
                "Sealed single-serve commercial packaging. Refrigeration maintained throughout.",
                now.minus(1, ChronoUnit.HOURS),
                now.plus(2, ChronoUnit.HOURS),
                StorageCondition.REFRIGERATED,
                new Location("200 5th Ave, New York, NY 10010", 40.7423, -73.9898)
        );
        don5.setStatus(DonationStatus.PICKED_UP);
        don5.setClaimedByNgoId(hopePantry.getId());
        don5.setClaimedByNgoName(hopePantry.getName());
        don5.setAssignedVolunteerId(volunteerUser.getId());
        don5.setAssignedVolunteerName(volunteerUser.getName());
        donationRepository.save(don5);

        Claim claim5 = new Claim("clm-5", don5.getId(), hopePantry.getId(), hopePantry.getName(), 50, true);
        claim5.setStatus(ClaimStatus.IN_TRANSIT);
        claimRepository.save(claim5);

        Pickup pickup5 = new Pickup("pk-5", claim5.getId(), don5.getId(), volunteerUser.getId(), volunteerUser.getName());
        pickup5.setStatus(PickupStatus.COLLECTED);
        pickup5.setPickupTime(now.minus(20, ChronoUnit.MINUTES));
        pickupRepository.save(pickup5);

        // 3f. COMPLETED 1 - Fulfilled historical donation
        Donation don6 = new Donation(
                "don-6",
                donorUser.getId(),
                donorUser.getName(),
                "Hearty Lentil Soup & Whole Grain Bread",
                FoodCategory.COOKED_MEALS,
                60.0,
                "portions",
                60,
                now.minus(24, ChronoUnit.HOURS),
                "Delivered and consumed by community kitchen.",
                now.minus(22, ChronoUnit.HOURS),
                now.minus(18, ChronoUnit.HOURS),
                StorageCondition.HOT_HELD,
                new Location("100 Broadway, New York, NY 10005", 40.7077, -74.0116)
        );
        don6.setStatus(DonationStatus.COMPLETED);
        don6.setClaimedByNgoId(stJudeHub.getId());
        don6.setClaimedByNgoName(stJudeHub.getName());
        don6.setAssignedVolunteerId(volunteerUser.getId());
        don6.setAssignedVolunteerName(volunteerUser.getName());
        donationRepository.save(don6);

        Claim claim6 = new Claim("clm-6", don6.getId(), stJudeHub.getId(), stJudeHub.getName(), 60, true);
        claim6.setStatus(ClaimStatus.FULFILLED);
        claimRepository.save(claim6);

        Pickup pickup6 = new Pickup("pk-6", claim6.getId(), don6.getId(), volunteerUser.getId(), volunteerUser.getName());
        pickup6.setStatus(PickupStatus.CONFIRMED);
        pickup6.setPickupTime(now.minus(20, ChronoUnit.HOURS));
        pickup6.setDeliveryTime(now.minus(19, ChronoUnit.HOURS));
        pickupRepository.save(pickup6);

        // 3g. AVAILABLE - Chennai T. Nagar Tiffin & Sambar Surplus
        Donation don7 = new Donation(
                "don-7",
                donorUser.getId(),
                donorUser.getName(),
                "South Indian Tiffin, Mini Idlis & Ghee Sambar Surplus",
                FoodCategory.COOKED_MEALS,
                40.0,
                "portions",
                40,
                now.minus(1, ChronoUnit.HOURS),
                "Fresh banquet tiffin kept in insulated thermal containers (>65°C). Vegetarian, peanut-free.",
                now,
                now.plus(4, ChronoUnit.HOURS),
                StorageCondition.HOT_HELD,
                new Location("Pondy Bazaar, T. Nagar, Chennai, Tamil Nadu 600017", 13.0418, 80.2341)
        );
        donationRepository.save(don7);

        // 3h. AVAILABLE - Chennai Mylapore Fresh Artisan Bread & Rolls
        Donation don8 = new Donation(
                "don-8",
                bakerUser.getId(),
                bakerUser.getName(),
                "Freshly Baked Millet Loaves & Whole Grain Buns",
                FoodCategory.BAKERY,
                35.0,
                "pieces",
                35,
                now.minus(2, ChronoUnit.HOURS),
                "Artisan millet and multigrain loaves baked fresh this morning. Sealed food-grade kraft bags. Contains wheat.",
                now,
                now.plus(8, ChronoUnit.HOURS),
                StorageCondition.AMBIENT_DRY,
                new Location("Luz Church Road, Mylapore, Chennai, Tamil Nadu 600004", 13.0336, 80.2678)
        );
        donationRepository.save(don8);

        // 4. Seed Audit Events
        auditEventRepository.save(new AuditEvent(
                null,
                adminUser != null ? adminUser.getId() : "system-onboarding",
                adminUser != null ? adminUser.getName() : "Verification System (Demo)",
                "ADMIN",
                "ORGANISATION", hopePantry.getId(), "VERIFIED", "Verified organisation registration credentials (Fictional Demo Data)"
        ));
        auditEventRepository.save(new AuditEvent(
                null, donorUser.getId(), donorUser.getName(), "DONOR",
                "DONATION", don1.getId(), "CREATED", "Published Mediterranean Quinoa listing"
        ));

        // 5. Seed an initial report for Admin review
        reportRepository.save(new Report(
                null, ngoUser.getId(), ngoUser.getName(),
                "DONATION", don6.getId(), "OTHER", "Demonstration report: Packaging label had minor condensation, but food temperature was well within safe limits."
        ));

        log.info("ShareBite demo data successfully seeded!");
    }

    private void seedChennaiLocations() {
        Instant now = Instant.now();
        Organisation annapoornaTrust = new Organisation(
                "org-annapoorna-chennai",
                "Annapoorna Food Rescue Trust",
                "FOOD_BANK",
                "4th Avenue, Anna Nagar, Chennai, Tamil Nadu 600040",
                new GeoCoordinates(13.0850, 80.2101),
                VerificationStatus.VERIFIED,
                200,
                "Dr. Sundaram Raman",
                "+91-44-2621-0199",
                "annapoorna@sharebite.demo",
                "NGO-TN-CH-48921"
        );
        organisationRepository.save(annapoornaTrust);

        Donation don7 = new Donation(
                "don-7",
                "usr-donor-1",
                "GreenBite Gourmet Catering",
                "South Indian Tiffin, Mini Idlis & Ghee Sambar Surplus",
                FoodCategory.COOKED_MEALS,
                40.0,
                "portions",
                40,
                now.minus(1, ChronoUnit.HOURS),
                "Fresh banquet tiffin kept in insulated thermal containers (>65°C). Vegetarian, peanut-free.",
                now,
                now.plus(4, ChronoUnit.HOURS),
                StorageCondition.HOT_HELD,
                new Location("Pondy Bazaar, T. Nagar, Chennai, Tamil Nadu 600017", 13.0418, 80.2341)
        );
        donationRepository.save(don7);

        Donation don8 = new Donation(
                "don-8",
                "usr-donor-2",
                "Artisan Crust Bakery",
                "Freshly Baked Millet Loaves & Whole Grain Buns",
                FoodCategory.BAKERY,
                35.0,
                "pieces",
                35,
                now.minus(2, ChronoUnit.HOURS),
                "Artisan millet and multigrain loaves baked fresh this morning. Sealed food-grade kraft bags. Contains wheat.",
                now,
                now.plus(8, ChronoUnit.HOURS),
                StorageCondition.AMBIENT_DRY,
                new Location("Luz Church Road, Mylapore, Chennai, Tamil Nadu 600004", 13.0336, 80.2678)
        );
        donationRepository.save(don8);
        log.info("Chennai location demo data seeded successfully: don-7, don-8, org-annapoorna-chennai");
    }

    private User reconcileOwnerAdminAccount() {
        if (adminEmail == null || adminEmail.isBlank()) {
            return null;
        }
        String normalizedAdminEmail = adminEmail.trim().toLowerCase();

        // Remove legacy demo admin and revoke ADMIN role from any non-owner account
        userRepository.findByEmail("admin@sharebite.demo").ifPresent(legacy -> {
            if (!legacy.getEmail().equalsIgnoreCase(normalizedAdminEmail)) {
                userRepository.delete(legacy);
                log.info("Removed legacy demo admin account (admin@sharebite.demo) to enforce exclusive owner access.");
            }
        });

        userRepository.findByRole(Role.ADMIN).forEach(u -> {
            if (!u.getEmail().equalsIgnoreCase(normalizedAdminEmail)) {
                userRepository.delete(u);
                log.warn("Removed unauthorized ADMIN account: {}", u.getEmail());
            }
        });

        return userRepository.findByEmail(normalizedAdminEmail)
                .map(existing -> {
                    boolean changed = false;
                    if (existing.getRole() != Role.ADMIN) {
                        existing.setRole(Role.ADMIN);
                        changed = true;
                    }
                    if (existing.getVerificationStatus() != VerificationStatus.VERIFIED) {
                        existing.setVerificationStatus(VerificationStatus.VERIFIED);
                        changed = true;
                    }
                    if (existing.getPasswordHash() == null || existing.getPasswordHash().isBlank()) {
                        if (adminSeedPassword != null && !adminSeedPassword.isBlank()) {
                            existing.setPasswordHash(passwordEncoder.encode(adminSeedPassword));
                            existing.setPasswordSetupRequired(false);
                        } else {
                            existing.setPasswordSetupRequired(true);
                        }
                        changed = true;
                    }
                    return changed ? userRepository.save(existing) : existing;
                })
                .orElseGet(() -> {
                    User owner = new User();
                    owner.setId("usr-owner-admin");
                    owner.setName("Platform Owner (Admin)");
                    owner.setEmail(normalizedAdminEmail);
                    owner.setRole(Role.ADMIN);
                    owner.setVerificationStatus(VerificationStatus.VERIFIED);
                    if (adminSeedPassword != null && !adminSeedPassword.isBlank()) {
                        owner.setPasswordHash(passwordEncoder.encode(adminSeedPassword));
                        owner.setPasswordSetupRequired(false);
                    } else {
                        owner.setPasswordHash(null);
                        owner.setPasswordSetupRequired(true);
                    }
                    User saved = userRepository.save(owner);
                    log.info("Provisioned exclusive owner ADMIN account for {}. Password setup required: {}",
                            normalizedAdminEmail, saved.isPasswordSetupRequired());
                    return saved;
                });
    }
}
