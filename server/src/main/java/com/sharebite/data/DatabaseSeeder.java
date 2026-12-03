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
            if (!organisationRepository.existsById("org-in-bengaluru")) {
                log.info("Expanding ShareBite network with Indian state hubs and international branches...");
                seedIndiaAndGlobalExpansion();
            }
            if (!claimRepository.existsById("clm-in-che-1")) {
                log.info("Seeding Indian hub courier rescue missions...");
                seedIndianMissions();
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

        // 6. Seed Pan-India State Hubs and International Partner Branches
        seedIndiaAndGlobalExpansion();

        // 7. Seed Indian Courier Rescue Missions (4 open + 1 active assigned)
        seedIndianMissions();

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

    private void seedIndiaAndGlobalExpansion() {
        Instant now = Instant.now();

        List<Organisation> expansionOrgs = java.util.Arrays.asList(
                // Major Indian State Hubs
                new Organisation("org-in-coimbatore", "Kongu Annadhanam Rescue Hub", "COMMUNITY_KITCHEN",
                        "RS Puram, Coimbatore, Tamil Nadu 641002", new GeoCoordinates(11.0168, 76.9558),
                        VerificationStatus.VERIFIED, 180, "Karthik Subramanian", "+91-422-254-0102", "coimbatore@sharebite.demo", "NGO-TN-CBE-1042"),
                new Organisation("org-in-bengaluru", "Bengaluru Zero-Waste Pantry", "FOOD_BANK",
                        "100 Feet Rd, Indiranagar, Bengaluru, Karnataka 560038", new GeoCoordinates(12.9716, 77.5946),
                        VerificationStatus.VERIFIED, 260, "Ananya Rao", "+91-80-4112-0188", "bengaluru@sharebite.demo", "NGO-KA-BLR-2291"),
                new Organisation("org-in-hyderabad", "Deccan Seva Food Bank", "FOOD_BANK",
                        "Road No. 12, Banjara Hills, Hyderabad, Telangana 500034", new GeoCoordinates(17.3850, 78.4867),
                        VerificationStatus.VERIFIED, 240, "Srinivas Reddy", "+91-40-2335-0190", "hyderabad@sharebite.demo", "NGO-TS-HYD-3310"),
                new Organisation("org-in-kochi", "Ernakulam Coastal Relief Kitchen", "SHELTER",
                        "MG Road, Ernakulam, Kochi, Kerala 682016", new GeoCoordinates(9.9312, 76.2673),
                        VerificationStatus.VERIFIED, 140, "Meera Nair", "+91-484-236-0145", "kochi@sharebite.demo", "NGO-KL-COK-4421"),
                new Organisation("org-in-mumbai", "Sahyadri Community Roti Bank", "FOOD_BANK",
                        "Linking Rd, Bandra West, Mumbai, Maharashtra 400050", new GeoCoordinates(19.0760, 72.8777),
                        VerificationStatus.VERIFIED, 320, "Rohan Deshmukh", "+91-22-2640-0111", "mumbai@sharebite.demo", "NGO-MH-MUM-5501"),
                new Organisation("org-in-pune", "Pune Vidyarthi & Shelter Kitchen", "COMMUNITY_KITCHEN",
                        "FC Road, Shivajinagar, Pune, Maharashtra 411004", new GeoCoordinates(18.5204, 73.8567),
                        VerificationStatus.VERIFIED, 190, "Sneha Kulkarni", "+91-20-2553-0162", "pune@sharebite.demo", "NGO-MH-PUN-5502"),
                new Organisation("org-in-ahmedabad", "Sabarmati Anna Kshetra Trust", "FOOD_BANK",
                        "CG Road, Navrangpura, Ahmedabad, Gujarat 380009", new GeoCoordinates(23.0225, 72.5714),
                        VerificationStatus.VERIFIED, 210, "Harshil Patel", "+91-79-2640-0175", "ahmedabad@sharebite.demo", "NGO-GJ-AMD-6612"),
                new Organisation("org-in-delhi", "Indraprastha Hunger Relief Hub", "FOOD_BANK",
                        "Connaught Place, New Delhi, Delhi 110001", new GeoCoordinates(28.6139, 77.2090),
                        VerificationStatus.VERIFIED, 350, "Vikram Malhotra", "+91-11-2341-0199", "delhi@sharebite.demo", "NGO-DL-DEL-7701"),
                new Organisation("org-in-jaipur", "Jaipur Pink City Annapoorna Hub", "COMMUNITY_KITCHEN",
                        "MI Road, Panch Batti, Jaipur, Rajasthan 302001", new GeoCoordinates(26.9124, 75.7873),
                        VerificationStatus.VERIFIED, 175, "Gayatri Rathore", "+91-141-237-0140", "jaipur@sharebite.demo", "NGO-RJ-JAI-8803"),
                new Organisation("org-in-lucknow", "Awadh Community Food Pantry", "FOOD_BANK",
                        "Gomti Nagar, Lucknow, Uttar Pradesh 226010", new GeoCoordinates(26.8467, 80.9462),
                        VerificationStatus.VERIFIED, 160, "Arjun Verma", "+91-522-230-0155", "lucknow@sharebite.demo", "NGO-UP-LKO-9914"),
                new Organisation("org-in-chandigarh", "Tricity Cold-Chain Shelter Hub", "SHELTER",
                        "Sector 17, Chandigarh 160017", new GeoCoordinates(30.7333, 76.7794),
                        VerificationStatus.VERIFIED, 150, "Simran Kaur", "+91-172-270-0122", "chandigarh@sharebite.demo", "NGO-CH-IXC-1029"),
                new Organisation("org-in-indore", "Malwa Zero-Waste Kitchen", "COMMUNITY_KITCHEN",
                        "Vijay Nagar, Indore, Madhya Pradesh 452010", new GeoCoordinates(22.7196, 75.8577),
                        VerificationStatus.VERIFIED, 170, "Pratik Joshi", "+91-731-255-0134", "indore@sharebite.demo", "NGO-MP-IDR-1138"),
                new Organisation("org-in-kolkata", "Bengal Humanity Food Network", "FOOD_BANK",
                        "Park Street, Kolkata, West Bengal 700016", new GeoCoordinates(22.5726, 88.3639),
                        VerificationStatus.VERIFIED, 280, "Rituparna Sen", "+91-33-2229-0166", "kolkata@sharebite.demo", "NGO-WB-CCU-1247"),
                new Organisation("org-in-bhubaneswar", "Kalinga Community Pantry", "FOOD_BANK",
                        "Saheed Nagar, Bhubaneswar, Odisha 751007", new GeoCoordinates(20.2961, 85.8245),
                        VerificationStatus.VERIFIED, 150, "Subham Mohanty", "+91-674-254-0181", "bhubaneswar@sharebite.demo", "NGO-OD-BBI-1356"),
                new Organisation("org-in-guwahati", "Brahmaputra Valley Food Relief", "SHELTER",
                        "GS Road, Christian Basti, Guwahati, Assam 781005", new GeoCoordinates(26.1445, 91.7362),
                        VerificationStatus.VERIFIED, 130, "Ananya Bora", "+91-361-234-0177", "guwahati@sharebite.demo", "NGO-AS-GAU-1465"),

                // International Partner Branches
                new Organisation("org-intl-london", "Thames Surplus Food Collective (UK)", "FOOD_BANK",
                        "Camden High St, London NW1 7JN, United Kingdom", new GeoCoordinates(51.5074, -0.1278),
                        VerificationStatus.VERIFIED, 220, "Oliver Bennett", "+44-20-7946-0192", "london@sharebite.demo", "UK-CHAR-90122"),
                new Organisation("org-intl-singapore", "Marina Community Rescue Hub (SG)", "FOOD_BANK",
                        "Bugis Junction, Victoria St, Singapore 188021", new GeoCoordinates(1.3521, 103.8198),
                        VerificationStatus.VERIFIED, 200, "Wei Ling Tan", "+65-6789-0144", "singapore@sharebite.demo", "SG-UEN-88412"),
                new Organisation("org-intl-dubai", "Emirates Hospitality Surplus Network (UAE)", "FOOD_BANK",
                        "Al Barsha 1, Dubai, United Arab Emirates", new GeoCoordinates(25.2048, 55.2708),
                        VerificationStatus.VERIFIED, 250, "Tariq Al Mansoor", "+971-4-555-0133", "dubai@sharebite.demo", "UAE-NPO-44109"),
                new Organisation("org-intl-toronto", "Maple Community Pantry (Canada)", "FOOD_BANK",
                        "Spadina Ave, Toronto, ON M5T 2C2, Canada", new GeoCoordinates(43.6532, -79.3832),
                        VerificationStatus.VERIFIED, 190, "Claire Moreau", "+1-416-555-0194", "toronto@sharebite.demo", "CA-BN-77213"),
                new Organisation("org-intl-sydney", "Harbour OzRescue Pantry (Australia)", "COMMUNITY_KITCHEN",
                        "George St, Sydney NSW 2000, Australia", new GeoCoordinates(-33.8688, 151.2093),
                        VerificationStatus.VERIFIED, 175, "Liam Cooper", "+61-2-9555-0170", "sydney@sharebite.demo", "AU-ACNC-33918"),
                new Organisation("org-intl-tokyo", "Shibuya Mottainai Food Share (Japan)", "COMMUNITY_KITCHEN",
                        "Dogenzaka, Shibuya City, Tokyo 150-0043, Japan", new GeoCoordinates(35.6762, 139.6503),
                        VerificationStatus.VERIFIED, 160, "Kenji Takahashi", "+81-3-5555-0182", "tokyo@sharebite.demo", "JP-NPO-20194"),
                new Organisation("org-intl-nairobi", "Savannah Harvest Redistribution Hub (Kenya)", "FOOD_BANK",
                        "Kenyatta Ave, Nairobi, Kenya", new GeoCoordinates(-1.2921, 36.8219),
                        VerificationStatus.VERIFIED, 210, "Amina Wanjiku", "+254-20-555-0151", "nairobi@sharebite.demo", "KE-NGO-51892"),
                new Organisation("org-intl-berlin", "Spree Tafel Rescue Hub (Germany)", "FOOD_BANK",
                        "Alexanderplatz, 10178 Berlin, Germany", new GeoCoordinates(52.5200, 13.4050),
                        VerificationStatus.VERIFIED, 185, "Lukas Weber", "+49-30-555-0168", "berlin@sharebite.demo", "DE-VR-64012")
        );
        organisationRepository.saveAll(expansionOrgs);

        List<Donation> expansionDonations = java.util.Arrays.asList(
                new Donation("don-in-blr", "usr-donor-1", "GreenBite Gourmet Catering",
                        "Bisibele Bath, Curd Rice & Roasted Veg Corporate Buffet", FoodCategory.COOKED_MEALS,
                        60.0, "portions", 60, now.minus(1, ChronoUnit.HOURS),
                        "Hot-held in insulated steel cambros (>65C). Vegetarian, cashew garnish.",
                        now, now.plus(4, ChronoUnit.HOURS), StorageCondition.HOT_HELD,
                        new Location("Embassy Golf Links, Domlur, Bengaluru, Karnataka 560071", 12.9498, 77.6431)),
                new Donation("don-in-mum", "usr-donor-1", "GreenBite Gourmet Catering",
                        "Parsi Catering Dal, Jeera Rice & Multigrain Rotis", FoodCategory.COOKED_MEALS,
                        80.0, "portions", 80, now.minus(1, ChronoUnit.HOURS),
                        "Packed fresh from conference banquet. Maintained >64C.",
                        now, now.plus(5, ChronoUnit.HOURS), StorageCondition.HOT_HELD,
                        new Location("Nariman Point, Mumbai, Maharashtra 400021", 18.9256, 72.8242)),
                new Donation("don-in-del", "usr-donor-1", "GreenBite Gourmet Catering",
                        "Rajma Chawal, Paneer Tikka & Tandoori Roti Trays", FoodCategory.COOKED_MEALS,
                        90.0, "portions", 90, now.minus(1, ChronoUnit.HOURS),
                        "Vegetarian North Indian meal trays in food-grade foil containers. Dairy allergen.",
                        now, now.plus(4, ChronoUnit.HOURS), StorageCondition.HOT_HELD,
                        new Location("Janpath Road, Connaught Place, New Delhi 110001", 28.6289, 77.2195)),
                new Donation("don-in-hyd", "usr-donor-1", "GreenBite Gourmet Catering",
                        "Hyderabadi Veg Dum Biryani & Mirchi Ka Salan Packs", FoodCategory.COOKED_MEALS,
                        75.0, "portions", 75, now.minus(1, ChronoUnit.HOURS),
                        "Sealed single-serve meal boxes kept >65C. Contains sesame & peanuts in salan.",
                        now, now.plus(4, ChronoUnit.HOURS), StorageCondition.HOT_HELD,
                        new Location("HITEC City, Madhapur, Hyderabad, Telangana 500081", 17.4435, 78.3772)),
                new Donation("don-in-ccu", "usr-donor-2", "Artisan Crust Bakery",
                        "Whole Wheat Pav, Fruit Buns & Tea Loaves", FoodCategory.BAKERY,
                        50.0, "pieces", 50, now.minus(2, ChronoUnit.HOURS),
                        "Baked fresh this morning in sealed kraft bags. Contains wheat.",
                        now, now.plus(8, ChronoUnit.HOURS), StorageCondition.AMBIENT_DRY,
                        new Location("Camac Street, Kolkata, West Bengal 700017", 22.5494, 88.3536)),
                new Donation("don-in-jai", "usr-donor-1", "GreenBite Gourmet Catering",
                        "Rajasthani Dal Baati & Seasonal Fruit Crates", FoodCategory.PRODUCE,
                        45.0, "kg", 65, now.minus(3, ChronoUnit.HOURS),
                        "Fresh produce crates & sealed dry staples stored in cool pantry.",
                        now, now.plus(9, ChronoUnit.HOURS), StorageCondition.REFRIGERATED,
                        new Location("C-Scheme, Jaipur, Rajasthan 302001", 26.9048, 75.7985)),
                new Donation("don-in-amd", "usr-donor-2", "Artisan Crust Bakery",
                        "Gujarati Thepla Packs & Whole Grain Khakhra", FoodCategory.PACKAGED_GOODS,
                        55.0, "boxes", 55, now.minus(2, ChronoUnit.HOURS),
                        "Vacuum-sealed hygienic snack boxes. Vegetarian, nut-free.",
                        now, now.plus(12, ChronoUnit.HOURS), StorageCondition.AMBIENT_DRY,
                        new Location("SG Highway, Bodakdev, Ahmedabad, Gujarat 380054", 23.0387, 72.5117)),
                new Donation("don-in-cok", "usr-donor-1", "GreenBite Gourmet Catering",
                        "Kerala Appam, Veg Stew & Banana Produce Packs", FoodCategory.COOKED_MEALS,
                        40.0, "portions", 40, now.minus(1, ChronoUnit.HOURS),
                        "Packed hot in insulated containers. Coconut milk base, gluten-free.",
                        now, now.plus(3, ChronoUnit.HOURS), StorageCondition.HOT_HELD,
                        new Location("Marine Drive, Kochi, Kerala 682031", 9.9776, 76.2772)),
                new Donation("don-in-gau", "usr-donor-1", "GreenBite Gourmet Catering",
                        "Assamese Veg Thali & Citrus Fruit Surplus", FoodCategory.PRODUCE,
                        30.0, "kg", 45, now.minus(2, ChronoUnit.HOURS),
                        "Fresh chilled produce & sealed dry grains ready for shelter dispatch.",
                        now, now.plus(7, ChronoUnit.HOURS), StorageCondition.REFRIGERATED,
                        new Location("Pan Bazaar, Guwahati, Assam 781001", 26.1869, 91.7445)),

                // International Branch Sample Listings
                new Donation("don-intl-lon", "usr-donor-2", "Artisan Crust Bakery",
                        "Organic Sourdough Loaves & Pastries (London Chapter)", FoodCategory.BAKERY,
                        40.0, "pieces", 40, now.minus(2, ChronoUnit.HOURS),
                        "Ambient dry food-grade crates. Contains wheat & butter.",
                        now, now.plus(7, ChronoUnit.HOURS), StorageCondition.AMBIENT_DRY,
                        new Location("Soho Square, London W1D 3QR, United Kingdom", 51.5152, -0.1322)),
                new Donation("don-intl-sin", "usr-donor-1", "GreenBite Gourmet Catering",
                        "Hainanese Veg Rice Bowls & Fresh Fruit Cups (Singapore Chapter)", FoodCategory.COOKED_MEALS,
                        50.0, "portions", 50, now.minus(1, ChronoUnit.HOURS),
                        "Halal-friendly vegetarian conference surplus held >63C.",
                        now, now.plus(4, ChronoUnit.HOURS), StorageCondition.HOT_HELD,
                        new Location("Marina Bay Sands Convention Centre, Singapore 018956", 1.2834, 103.8607)),
                new Donation("don-intl-dxb", "usr-donor-1", "GreenBite Gourmet Catering",
                        "Arabic Mezze Platters, Hummus & Flatbread Packs (Dubai Chapter)", FoodCategory.COOKED_MEALS,
                        65.0, "portions", 65, now.minus(2, ChronoUnit.HOURS),
                        "Chilled catering trays held <4C. Contains sesame.",
                        now, now.plus(5, ChronoUnit.HOURS), StorageCondition.REFRIGERATED,
                        new Location("DIFC Gate Village, Dubai, UAE", 25.2116, 55.2816)),
                new Donation("don-intl-tor", "usr-donor-2", "Artisan Crust Bakery",
                        "Fresh Bagels, Dairy Yogurt & Apple Crates (Toronto Chapter)", FoodCategory.PRODUCE,
                        35.0, "kg", 50, now.minus(3, ChronoUnit.HOURS),
                        "Inspected intact produce and sealed bakery bags.",
                        now, now.plus(8, ChronoUnit.HOURS), StorageCondition.REFRIGERATED,
                        new Location("100 Queen St W, Toronto, ON M5H 2N2, Canada", 43.6525, -79.3835))
        );
        donationRepository.saveAll(expansionDonations);
        log.info("Pan-India (16 cities) and International (8 global chapters) expansion seeded successfully!");
    }

    private void seedIndianMissions() {
        Instant now = Instant.now();

        Organisation chennaiOrg = organisationRepository.findById("org-annapoorna-chennai").orElse(null);
        Organisation blrOrg = organisationRepository.findById("org-in-bengaluru").orElse(null);
        Organisation mumOrg = organisationRepository.findById("org-in-mumbai").orElse(null);
        Organisation hydOrg = organisationRepository.findById("org-in-hyd-mission").orElse(
                organisationRepository.findById("org-in-hyderabad").orElse(null));
        Organisation delOrg = organisationRepository.findById("org-in-delhi").orElse(null);

        String cheNgoId = chennaiOrg != null ? chennaiOrg.getId() : "org-annapoorna-chennai";
        String cheNgoName = chennaiOrg != null ? chennaiOrg.getName() : "Annapoorna Food Rescue Trust";
        String blrNgoId = blrOrg != null ? blrOrg.getId() : "org-in-bengaluru";
        String blrNgoName = blrOrg != null ? blrOrg.getName() : "Bengaluru Zero-Waste Pantry";
        String mumNgoId = mumOrg != null ? mumOrg.getId() : "org-in-mumbai";
        String mumNgoName = mumOrg != null ? mumOrg.getName() : "Sahyadri Community Roti Bank";
        String hydNgoId = hydOrg != null ? hydOrg.getId() : "org-in-hyderabad";
        String hydNgoName = hydOrg != null ? hydOrg.getName() : "Deccan Seva Food Bank";
        String delNgoId = delOrg != null ? delOrg.getId() : "org-in-delhi";
        String delNgoName = delOrg != null ? delOrg.getName() : "Indraprastha Hunger Relief Hub";

        // 1. Chennai Open Mission (Awaiting Volunteer)
        Donation donChe = new Donation(
                "don-in-che-mission", "usr-donor-1", "GreenBite Gourmet Catering",
                "Adyar Hot Sambar, Mini Idli & Curd Rice Trays",
                FoodCategory.COOKED_MEALS, 45.0, "portions", 45,
                now.minus(1, ChronoUnit.HOURS),
                "Packed fresh in insulated stainless steel cambros (>65C). Vegetarian, peanut-free.",
                now, now.plus(4, ChronoUnit.HOURS), StorageCondition.HOT_HELD,
                new Location("Sardar Patel Rd, Adyar, Chennai, Tamil Nadu 600020", 13.0067, 80.2565)
        );
        donChe.setStatus(DonationStatus.RESERVED);
        donChe.setClaimedByNgoId(cheNgoId);
        donChe.setClaimedByNgoName(cheNgoName);
        donationRepository.save(donChe);
        claimRepository.save(new Claim("clm-in-che-1", donChe.getId(), cheNgoId, cheNgoName, 45, true));

        // 2. Bengaluru Open Mission (Awaiting Volunteer)
        Donation donBlr = new Donation(
                "don-in-blr-mission", "usr-donor-1", "GreenBite Gourmet Catering",
                "Corporate Tech-Park Veg Biryani & Pulao Packs",
                FoodCategory.COOKED_MEALS, 60.0, "boxes", 60,
                now.minus(1, ChronoUnit.HOURS),
                "Maintained in insulated food-grade thermal crates (>64C). Sealed single-serve packs.",
                now, now.plus(5, ChronoUnit.HOURS), StorageCondition.HOT_HELD,
                new Location("Outer Ring Rd, Bellandur, Bengaluru, Karnataka 560103", 12.9279, 77.6762)
        );
        donBlr.setStatus(DonationStatus.RESERVED);
        donBlr.setClaimedByNgoId(blrNgoId);
        donBlr.setClaimedByNgoName(blrNgoName);
        donationRepository.save(donBlr);
        claimRepository.save(new Claim("clm-in-blr-1", donBlr.getId(), blrNgoId, blrNgoName, 60, true));

        // 3. Mumbai Open Mission (Awaiting Volunteer)
        Donation donMum = new Donation(
                "don-in-mum-mission", "usr-donor-1", "GreenBite Gourmet Catering",
                "Hot Chapati, Dal Makhani & Veg Sabzi Meals",
                FoodCategory.COOKED_MEALS, 70.0, "portions", 70,
                now.minus(1, ChronoUnit.HOURS),
                "Fresh corporate canteen surplus held >65C in hygienic containers.",
                now, now.plus(4, ChronoUnit.HOURS), StorageCondition.HOT_HELD,
                new Location("Senapati Bapat Marg, Lower Parel, Mumbai, Maharashtra 400013", 18.9977, 72.8286)
        );
        donMum.setStatus(DonationStatus.RESERVED);
        donMum.setClaimedByNgoId(mumNgoId);
        donMum.setClaimedByNgoName(mumNgoName);
        donationRepository.save(donMum);
        claimRepository.save(new Claim("clm-in-mum-1", donMum.getId(), mumNgoId, mumNgoName, 70, true));

        // 4. Hyderabad Open Mission (Awaiting Volunteer)
        Donation donHyd = new Donation(
                "don-in-hyd-mission", "usr-donor-2", "Artisan Crust Bakery",
                "Millet Bread Loaves, Buns & Fruit Muffin Crates",
                FoodCategory.BAKERY, 50.0, "pieces", 50,
                now.minus(2, ChronoUnit.HOURS),
                "Sealed kraft food bags baked this morning. Ambient dry storage.",
                now, now.plus(7, ChronoUnit.HOURS), StorageCondition.AMBIENT_DRY,
                new Location("Road No. 36, Jubilee Hills, Hyderabad, Telangana 500033", 17.4311, 78.4090)
        );
        donHyd.setStatus(DonationStatus.RESERVED);
        donHyd.setClaimedByNgoId(hydNgoId);
        donHyd.setClaimedByNgoName(hydNgoName);
        donationRepository.save(donHyd);
        claimRepository.save(new Claim("clm-in-hyd-1", donHyd.getId(), hydNgoId, hydNgoName, 50, true));

        // 5. New Delhi Active Mission (Assigned to demo Volunteer if present)
        User volunteer = userRepository.findByEmail("volunteer@sharebite.demo").orElse(null);
        Donation donDel = new Donation(
                "don-in-del-mission", "usr-donor-1", "GreenBite Gourmet Catering",
                "North Indian Thali, Paneer Curry & Tandoori Roti Packs",
                FoodCategory.COOKED_MEALS, 55.0, "portions", 55,
                now.minus(1, ChronoUnit.HOURS),
                "Hot-held meal boxes (>65C). Vegetarian, dairy allergen noted.",
                now, now.plus(5, ChronoUnit.HOURS), StorageCondition.HOT_HELD,
                new Location("Pusa Rd, Karol Bagh, New Delhi, Delhi 110005", 28.6442, 77.1889)
        );
        donDel.setStatus(DonationStatus.RESERVED);
        donDel.setClaimedByNgoId(delNgoId);
        donDel.setClaimedByNgoName(delNgoName);

        Claim claimDel = new Claim("clm-in-del-1", donDel.getId(), delNgoId, delNgoName, 55, true);
        if (volunteer != null && !pickupRepository.existsById("pk-in-del-1")) {
            donDel.setAssignedVolunteerId(volunteer.getId());
            donDel.setAssignedVolunteerName(volunteer.getName());
            donationRepository.save(donDel);
            claimRepository.save(claimDel);

            Pickup pickupDel = new Pickup("pk-in-del-1", claimDel.getId(), donDel.getId(), volunteer.getId(), volunteer.getName());
            pickupDel.setStatus(PickupStatus.ASSIGNED);
            pickupDel.setNotes("Ready for donor pickup verification in New Delhi");
            pickupRepository.save(pickupDel);
        } else {
            donationRepository.save(donDel);
            claimRepository.save(claimDel);
        }

        log.info("Indian hub courier missions seeded: Chennai, Bengaluru, Mumbai, Hyderabad (open) + New Delhi (assigned).");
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
