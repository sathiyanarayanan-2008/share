# ShareBite — Innovation India Round 2 Submission Report

---

## 1. Project Title & Domain

- **Project Title:** ShareBite – Smart Food Rescue & Surplus Redistribution Platform
- **Hackathon Stage:** Innovation India – Round 2 (Project Development & Submission)
- **Domain:** Social Impact Tech / Agri-Food Logistics / Circular Economy & Sustainability (SDG 2: Zero Hunger, SDG 12: Responsible Consumption & Production, SDG 13: Climate Action)

---

## 2. Executive Summary

ShareBite is a production-structured, zero-cost full-stack web platform engineered to rescue safe, edible commercial surplus food before spoilage and coordinate last-mile redistribution to verified NGOs, community kitchens, and shelters.

Built with **Java 21 / Spring Boot 3.3.4**, **MongoDB**, and **React 18 / TypeScript / Leaflet**, ShareBite addresses the major operational failure modes of community food rescue: **duplicate claim race conditions** (eliminated via atomic MongoDB `findAndModify` locks), **opaque matching** (replaced by a deterministic, explainable weighted scoring formula), **unverified handovers** (enforced via single-use SHA-256 QR tokens), and **food safety liability** (governed via mandatory preparation timestamps, storage declarations, weather-aware handling alerts, and recipient inspection checklists without falsely claiming food safety certification).

---

## 3. Real-World Problem Statement

Commercial caterers, bakeries, restaurants, and banquet venues generate significant daily edible food surplus, while nearby shelters and food pantries face constant shortages. Existing manual coordination via phone calls or messaging apps fails in practice due to:

1. **Double-Booking Race Conditions:** Two shelters see the same surplus listing and send couriers simultaneously, wasting volunteer fuel and delaying rescue past safe temperature windows.
2. **Short Perishable Windows:** Cooked meals and dairy items spoil rapidly if pickup cutoffs and ambient heat/rain transport risks are not tracked.
3. **Lack of Custody Accountability:** Without verifiable physical handover records, donors face liability uncertainty and NGOs cannot confirm chain-of-custody integrity.
4. **High Coordination Cost:** Small food banks cannot afford commercial dispatch software or paid SaaS APIs.

---

## 4. Proposed Solution

ShareBite provides a **role-based real-time coordination network** connecting four distinct actors—**Commercial Donors**, **Verified NGOs**, **Volunteer Couriers**, and an **Exclusive Platform Administrator**—powered entirely by $0/month infrastructure and resilient open APIs:

- **Donors** publish surplus batches with Photon/OpenStreetMap geocoded locations, Open-Meteo ambient weather cold-chain alerts, preparation timestamps, storage types (`HOT_HELD`, `REFRIGERATED`, `FROZEN`, `AMBIENT_DRY`), allergen disclosures, and pickup cutoff deadlines.
- **NGOs** browse an interactive Leaflet OpenStreetMap radar, filter donations by Haversine radius (`All`, `2 km`, `5 km`, `10 km`, `20 km`), inspect deterministic match scores, accept the mandatory Food Safety Inspection Checklist, and reserve batches atomically.
- **Volunteers** claim active pickup runs, generate/verify single-use **SHA-256 QR handover codes** at the donor kitchen, and deliver to the NGO facility.
- **Recipient NGOs** verify receipt on site (or via delivery QR token), transitioning the rescue mission to `COMPLETED` and updating platform-wide impact metrics (`Meals Rescued`, `Kg Diverted`, `CO2e Avoided`).

---

## 5. Unique Innovation & Novelty

| Challenge | Conventional Apps | ShareBite Innovation |
| :--- | :--- | :--- |
| **Concurrent Claims** | Application-level checks that fail under concurrent requests | **Atomic MongoDB `findAndModify`** conditional update (`id` + `status=AVAILABLE`) guarantees exactly 1 winner and `409 Conflict` for others (`DonationConcurrencyClaimTest` + `ConcurrencyStressIntegrationTest` verified under 20 threads). |
| **Matching Logic** | Opaque or random ordering | **Deterministic Operational Formula** (`45% Proximity + 30% Capacity + 25% Urgency`) with per-listing mathematical explanation modal (`MatchingExplainerModal`). |
| **Handover Integrity** | Honor-system clicks | **Single-Use SHA-256 Token Vault** with 20-minute expiration, immediately wiped (`null`) upon consumption to prevent replay attacks (`HandoverTokenSecurityAuditTest`). |
| **Food Safety Liability** | Ambiguous claims of "certified" food | **Explicit Facilitation Notice** (disclaiming certification) paired with mandatory donor hygiene timestamps, 3-checkbox NGO safety acknowledgement, and **Open-Meteo** live ambient weather heat/rain alerts. |
| **Zero-Cost Resilience** | Paid Google Maps APIs that break when quotas run out | **Resilient TTL-Cached Open APIs** (`apiCache.ts`) wrapping OpenStreetMap, Photon Komoot, OSRM, and Open-Meteo with request deduplication, 300 ms debouncing, and automatic offline fallbacks. |

---

## 6. Implemented Features vs. Proposed Future Features

### A. Implemented & Verified in Current Codebase
- Role-based JWT authentication (`DONOR`, `NGO`, `VOLUNTEER`, `ADMIN`) with BCrypt password hashing (`AuthService.java`) and HTTP `403 Forbidden` mapping for Spring Security `AccessDeniedException` (`GlobalExceptionHandler.java`).
- Exclusive single-owner Admin lock (`ADMIN_EMAIL`), completed one-time **Create Password** setup (`setupRequired: false`), and **Forgot Password** reset via 6-digit SMTP OTP or one-time Backup Recovery Key (`SB-REC-...`) (`AuthController.java`, `LoginPage.tsx`).
- Full donation lifecycle CRUD with state transition guards: `AVAILABLE -> RESERVED -> PICKED_UP -> COMPLETED` (plus `CANCELLED` before pickup) (`DonationService.java`).
- Atomic reservation locking (`ClaimService.java`) and IDOR protection preventing competitor NGOs or unassigned couriers from altering missions (`IdorAuthorizationAuditTest.java`).
- Volunteer Available Missions Queue (`GET /api/pickups/available`, India-first sorting and `All Hubs` / `India Hubs` / `Global Hubs` filtering in `VolunteerDashboard.tsx`) plus NGO/Admin volunteer courier dispatch (`GET /api/pickups/volunteers`, `POST /api/pickups/{claimId}/assign`).
- Deterministic weighted matching engine (`MatchingService.java`) with transparent client UI (`MatchingExplainerModal.tsx`).
- Interactive Leaflet + OpenStreetMap map (`MapView.tsx` with `isolate z-0` modal stacking protection), defaulting to **All India** (`[21.1458, 79.0882]`) with quick presets (`All India`, `Chennai`, `Bengaluru`, `Mumbai`, `Delhi`, `Global Hubs`) and radius filters (`All`, `2`, `5`, `10`, `20 km`).
- Pan-India & Global Rescue Network (`DatabaseSeeder.java`): `28` verified NGO hubs across **16 Indian cities** (Chennai, Coimbatore, Bengaluru, Hyderabad, Kochi, Mumbai, Pune, Ahmedabad, New Delhi, Jaipur, Lucknow, Chandigarh, Indore, Kolkata, Bhubaneswar, Guwahati) and **8 international partner chapters** (London, Singapore, Dubai, Toronto, Sydney, Tokyo, Nairobi, Berlin) plus NYC, with seeded Indian courier rescue missions.
- Smart address autocomplete via **Photon by Komoot** (`SmartAddressInput.tsx`) and live ambient heat/rain cold-chain advisories via **Open-Meteo** (`freeApiService.ts`).
- Single-use SHA-256 QR handover code generation (`QrModal.tsx`) and verification (`PickupService.java`).
- Cold-start resilience for Render Free Tier (`client.ts` auto-retry + `warmupBackend()` + `ServerWakeBanner.tsx`).
- Live cloud deployment active across **Vercel** (`https://share-one-pearl.vercel.app`), **Render Docker** (`https://sharebite-backend-fvhf.onrender.com`), and **MongoDB Atlas** (`Cluster0`).
- Live public aggregate analytics endpoint (`GET /api/donations/public/analytics`) and MongoDB ping health check (`GET /api/health`).

### B. Proposed Future Enhancements (Not Yet Implemented)
- Native mobile camera barcode/QR scanner (currently uses QR display + copy/paste manual backup token input).
- Real-time WebSocket / Server-Sent Events push notifications (currently notification counts fetch via REST).
- Multi-drop route optimization for volunteer couriers handling batched rescues.

---

## 7. Actual Technology Stack (Verified from Workspace Files)

| Layer | Technology & Version | Verification Source |
| :--- | :--- | :--- |
| **Frontend Core** | React `18.3.1`, TypeScript `5.6.3`, Vite `5.4.8` | `client/package.json` |
| **UI & Styling** | Tailwind CSS `3.4.13`, Lucide React `0.453.0`, Framer Motion `11.11.8` | `client/package.json` |
| **Routing & HTTP** | React Router DOM `6.27.0`, Axios `1.7.7` | `client/package.json` |
| **Maps & QR** | Leaflet `1.9.4`, React-Leaflet `4.2.1`, `qrcode.react` `4.0.1` | `client/package.json` |
| **Backend Core** | Java `21`, Spring Boot `3.3.4` (`spring-boot-starter-web`, `security`, `validation`, `data-mongodb`, `mail`) | `server/pom.xml` |
| **Auth Tokens** | JJWT `0.12.6`, BCrypt, SHA-256 `MessageDigest` | `server/pom.xml`, `PickupService.java` |
| **Database** | MongoDB (`mongodb://localhost:27017/sharebite` locally; Atlas `MONGODB_URI` ready) with `@Indexed` & `@Version` | `application.properties`, `server/src/main/java/com/sharebite/model/*.java` |
| **External Free APIs** | OpenStreetMap Tiles, Photon Komoot Geocoding, Open-Meteo Weather, OSRM Routing, Optional Gemini 1.5 Flash Proxy | `MapView.tsx`, `freeApiService.ts`, `ExternalApiProxyController.java` |
| **Testing & CI** | JUnit 5, Mockito, Vitest `2.1.2`, GitHub Actions (`.github/workflows/ci-cd.yml`) | `server/src/test/`, `client/src/tests/` |
| **Deployment Configs** | Docker (`server/Dockerfile`, `client/Dockerfile`, `docker-compose.yml`), Render (`render.yaml`), Vercel (`client/vercel.json`) | Root & `client/` configs |

---

## 8. Complete System Architecture

```mermaid
flowchart TD
    subgraph Actors["Platform Actors"]
        Donor["Commercial Donor\n(DONOR)"]
        NGO["Verified NGO / Shelter\n(NGO)"]
        Courier["Volunteer Courier\n(VOLUNTEER)"]
        Owner["Exclusive Platform Owner\n(ADMIN: sathyaviji2008@gmail.com)"]
    end

    subgraph Frontend["Frontend SPA (React 18 + Vite 5 + TypeScript + Vercel Ready)"]
        Landing["LandingPage & Public Impact Stats\n(/api/donations/public/analytics)"]
        AuthUI["LoginPage\n(Sign In | Create Password | Forgot Password)"]
        MapComp["MapView (Leaflet 1.9 + OpenStreetMap\nHaversine Radius & GPS Fallback)"]
        Dashboards["Role Dashboards\n(Donor / NGO / Volunteer / Admin)"]
        CacheLayer["ResilientApiCache (TTL + Dedup + Fallback)\nPhoton | Open-Meteo | OSRM"]
    end

    subgraph Backend["Backend REST API (Java 21 + Spring Boot 3.3.4 + Render Docker Ready)"]
        SecurityFilter["Spring Security + JwtAuthFilter\n(Owner-Locked ADMIN & Dynamic CORS)"]
        Controllers["Controllers (/api/auth, /donations,\n/claims, /pickups, /admin, /health, /proxy)"]
        Matching["MatchingService\n(45% Distance + 30% Capacity + 25% Urgency)"]
        ClaimLock["ClaimService\n(Atomic MongoOperations.findAndModify)"]
        Handover["PickupService\n(SHA-256 Single-Use 20m QR Tokens)"]
        MailOpt["Optional JavaMailSender SMTP OTP"]
    end

    subgraph Database["MongoDB Collections (Auto-Indexed)"]
        Users[("users\n@Indexed email")]
        Orgs[("organisations\n@Indexed verificationStatus, type")]
        Donations[("donations\n@Version optimistic lock\n@Indexed status, donorId, pickupDeadline")]
        Claims[("claims\n@Indexed donationId, ngoId, status")]
        Pickups[("pickups\n@Indexed volunteerId, claimId, status")]
        Audit[("audit_events & reports & notifications")]
    end

    Donor --> Dashboards
    NGO --> Dashboards
    Courier --> Dashboards
    Owner --> AuthUI --> Dashboards

    Landing --> MapComp
    Dashboards --> CacheLayer
    Dashboards -->|HTTPS JSON + JWT Bearer| SecurityFilter
    SecurityFilter --> Controllers
    Controllers --> Matching
    Controllers --> ClaimLock
    Controllers --> Handover
    Controllers --> MailOpt

    Matching --> Donations
    Matching --> Orgs
    ClaimLock --> Donations
    ClaimLock --> Claims
    Handover --> Pickups
    Controllers --> Users
    Controllers --> Audit
```

---

## 9. Database Schema (MongoDB Collections)

All models have `spring.data.mongodb.auto-index-creation=true` enabled in `application.properties`:

1. **`users`** (`User.java`)
   - `id` (`@Id`), `name`, `email` (`@Indexed(unique = true)`), `passwordHash`, `role` (`DONOR | NGO | VOLUNTEER | ADMIN`), `phone`, `verificationStatus` (`PENDING | VERIFIED | REJECTED`), `organisationId`, `passwordSetupRequired`, `recoveryKeyHash`, `resetTokenHash`, `resetTokenExpiresAt`, `createdAt`.
2. **`organisations`** (`Organisation.java`)
   - `id` (`@Id`), `name`, `type` (`@Indexed`), `address`, `geoCoordinates` (`latitude`, `longitude`), `verificationStatus` (`@Indexed`), `capacity` (servings/run), `contactPerson`, `contactPhone`, `contactEmail`, `registrationNumber`, `createdAt`.
3. **`donations`** (`Donation.java`)
   - `id` (`@Id`), `donorId` (`@Indexed`), `donorName`, `title`, `foodCategory` (`COOKED_MEALS | BAKERY | PRODUCE | DAIRY | PACKAGED | BEVERAGES`), `quantity`, `unit`, `estimatedServings`, `preparationTime`, `safeHandlingNotes`, `pickupStart`, `pickupDeadline` (`@Indexed`), `storageConditions` (`HOT_HELD | REFRIGERATED | FROZEN | AMBIENT_DRY`), `location` (`address`, `latitude`, `longitude`), `status` (`@Indexed`: `AVAILABLE | RESERVED | PICKED_UP | COMPLETED | CANCELLED | EXPIRED`), `claimedByNgoId` (`@Indexed`), `claimedByNgoName`, `assignedVolunteerId` (`@Indexed`), `assignedVolunteerName`, `createdAt`, `version` (`@Version`).
4. **`claims`** (`Claim.java`)
   - `id` (`@Id`), `donationId` (`@Indexed`), `ngoId` (`@Indexed`), `ngoName`, `status` (`@Indexed`: `RESERVED | IN_TRANSIT | FULFILLED | CANCELLED`), `reservedAt`, `allocatedServings`, `safetyAcknowledgementAccepted`.
5. **`pickups`** (`Pickup.java`)
   - `id` (`@Id`), `claimId` (`@Indexed`), `donationId` (`@Indexed`), `volunteerId` (`@Indexed`), `volunteerName`, `status` (`@Indexed`: `ASSIGNED | EN_ROUTE_TO_DONOR | COLLECTED | EN_ROUTE_TO_NGO | CONFIRMED | DELIVERED`), `pickupTime`, `deliveryTime`, `donorConfirmationTokenHash`, `ngoConfirmationTokenHash`, `tokenExpiresAt`, `notes`, `createdAt`.
6. **`notifications`** (`Notification.java`)
   - `id` (`@Id`), `userId` (`@Indexed`), `title`, `message`, `type`, `read` (`@Indexed`), `createdAt` (`@Indexed`).
7. **`audit_events`** (`AuditEvent.java`)
   - `id` (`@Id`), `actorId`, `actorName`, `actorRole`, `entityType`, `entityId` (`@Indexed`), `action`, `timestamp` (`@Indexed`), `details`.
8. **`reports`** (`Report.java`)
   - `id` (`@Id`), `reporterId`, `reporterName`, `targetType`, `targetId`, `reason`, `description`, `status` (`@Indexed`), `createdAt` (`@Indexed`).

---

## 10. Smart Matching Algorithm & Working Methodology

Implemented deterministically in `server/src/main/java/com/sharebite/service/MatchingService.java`:

$$\text{Overall Score} = 0.45 \times \text{DistanceScore} + 0.30 \times \text{CapacityScore} + 0.25 \times \text{WindowUrgencyScore}$$

1. **Geographic Proximity (`45%` weight):**
   - Uses the great-circle **Haversine formula** ($R_{\text{earth}} = 6371.0\text{ km}$) between donation coordinates and verified NGO coordinates.
   - `<= 1.0 km` -> `100.0`
   - `1.0 < d <= 30.0 km` -> $\max(10.0,\; 100.0 - (d - 1.0) \times 3.1)$
   - `> 30.0 km` -> $\max(0.0,\; 10.0 - (d - 30.0))$
2. **Capacity Alignment (`30%` weight):**
   - Compares NGO per-run `capacity` against donation `estimatedServings`.
   - If `capacity >= servings`: $\max(70.0,\; 100.0 - \min(4.0,\; (\text{capacity} - \text{servings})/\text{servings}) \times 7.5)$ (slight penalty if massively oversized for a tiny batch).
   - If `capacity < servings`: $\max(15.0,\; (\text{capacity}/\text{servings}) \times 75.0)$.
3. **Pickup Window Urgency (`25%` weight):**
   - Computes `hoursRemaining` until `pickupDeadline`.
   - `<= 0 hrs` -> `0.0`
   - `< 1.5 hrs` -> `98.0` if `distanceKm <= 8.0 km`, else `45.0` (prioritizes imminent rescues only for nearby NGOs who can realistically arrive in time)
   - `<= 4.0 hrs` -> `92.0` (prime action window)
   - `<= 12.0 hrs` -> `80.0`
   - `> 12.0 hrs` -> `65.0`

---

## 11. Map, GPS & QR Verification Implementation

- **Map Engine (`client/src/components/MapView.tsx`):**
  - Imports `leaflet/dist/leaflet.css` globally and enforces responsive nonzero container bounds (`h-[360px] sm:h-[440px] md:h-[500px]`).
  - Loads standard OpenStreetMap raster tiles (`https://tile.openstreetmap.org/{z}/{x}/{y}.png`) with OpenStreetMap attribution.
  - Triggers `map.invalidateSize()` on mount timers (`50 ms`, `200 ms`, `600 ms`), window `resize` events, and selection changes to prevent grey/blank tiles.
- **Geolocation & Radius Filtering (`client/src/utils/geo.ts`):**
  - Uses browser `navigator.geolocation.getCurrentPosition` (HTTPS / localhost secure context) and degrades gracefully on permission denial/timeout to pan-India map overview (`INDIA_CENTER [21.1458, 79.0882]`, zoom `5`), `CHENNAI_FALLBACK [13.0827, 80.2707]`, and regional focus presets (`All India`, `Chennai`, `Bengaluru`, `Mumbai`, `Delhi`, `Global Hubs`).
  - Client and server (`/api/donations/available?lat=...&lng=...&radiusKm=...`) filter active listings by Haversine distance (`All`, `2 km`, `5 km`, `10 km`, `20 km`).
- **Cryptographic QR Handover (`QrModal.tsx`, `PickupService.java`):**
  - Donor/NGO generates a random token (`SB-DONOR_HANDOVER-<8HEX>` or `SB-NGO_DELIVERY-<8HEX>`) rendered as an SVG QR code (`qrcode.react`) with a live 20-minute countdown timer and copyable backup string.
  - Server persists only the **SHA-256 hex digest** + `tokenExpiresAt`. Upon volunteer/NGO verification (`POST /api/pickups/{id}/verify`), the server checks role ownership, expiration, and strict hash equality, then immediately clears (`null`) the stored hash so tokens are single-use.

---

## 12. Security & Food-Safety Safeguards

- **Authentication & Access Control:** BCrypt password hashing; stateless JWT authentication; `SecurityConfig.java` locks `/api/admin/**` to `ROLE_ADMIN` and parses `CORS_ALLOWED_ORIGINS` strictly.
- **Exclusive Owner Admin Lock:** Only `ADMIN_EMAIL` (`sathyaviji2008@gmail.com`) is permitted `ROLE_ADMIN` across `DatabaseSeeder`, `AuthService`, and `JwtAuthFilter`. Public `ADMIN` self-registration and anonymous `ADMIN` demo login are blocked (`403 Forbidden`). First-time setup uses one-time `POST /api/auth/setup-password`, which locks permanently once configured and issues a SHA-256-hashed backup **Recovery Key** (`SB-REC-...`).
- **Concurrency & IDOR Protection:** `ClaimService` prevents double reservations atomically via `findAndModify`; `PickupService` and `ClaimService` block competitor NGOs and unassigned volunteers from modifying others' missions.
- **Food Safety Governance (Facilitation, Not Certification):** `FoodSafetyModal.tsx` and `Footer.tsx` explicitly state that **ShareBite facilitates logistics and does not certify food safety**. NGOs must inspect donor timestamps, storage temperatures, allergen disclosures, and check all 3 safety checklist boxes before the reserve action unlocks.

---

## 13. Actual Testing Results (Observed & Verified)

| Suite / Verification | Command / Method | Observed Result |
| :--- | :--- | :--- |
| **Backend Unit & Integration Tests** | `.\mvnw.cmd -f server/pom.xml test` | **PASS (26/26 tests, 0 failures, 0 errors, 0 skipped)** across `AuthControllerTest` (6), `ConcurrencyStressIntegrationTest` (1: 20 simultaneous threads -> 1 success + 19 `409 Conflict`), `DonationConcurrencyClaimTest` (2), `DonationStateTransitionTest` (4), `HandoverTokenSecurityAuditTest` (2), `IdorAuthorizationAuditTest` (2), `MatchingServiceTest` (3), `SecurityPermissionTest` (6, including `AccessDeniedException -> 403` and courier dispatch checks). |
| **Frontend Unit Tests & Build** | `npm --prefix client test -- --run` & `npm --prefix client run build` | **PASS (13/13 Vitest tests across 3 files + TypeScript/Vite build)** — `matching.test.ts` (3), `geo.test.ts` (6), `freeApi.test.ts` (4, including cold-start retry checks). |
| **Production Cloud Frontend (Vercel)** | `https://share-one-pearl.vercel.app` (`/`, `/ngo`, `/login`, `/volunteer`) | **PASS (`HTTP 200`)** — SPA routes refresh cleanly without 404; live JS bundle verified pointing to `sharebite-backend-fvhf.onrender.com`; CORS `Access-Control-Allow-Origin` verified. |
| **Production Cloud Backend & Atlas DB** | `GET https://sharebite-backend-fvhf.onrender.com/api/health`, `/organisations`, `/donations/available`, `/pickups/available` | **PASS (`HTTP 200`)** — `{"status":"UP","application":"ShareBite API","database":"UP","databaseName":"sharebite"}`; `28` verified hubs, `14` available donations, `29` total donations, and `10` open courier missions seeded/active in MongoDB Atlas. |
| **Live Cloud Security Checks** | Live requests to `sharebite-backend-fvhf.onrender.com` | **PASS (`403 Forbidden`)** — Anonymous `ADMIN` demo login and `ADMIN` self-registration blocked; duplicate claim rejected with `409 Conflict`; `sathyaviji2008@gmail.com` confirmed active (`setupRequired: false`). |
| **Live Cloud End-to-End Rescue Flow** | Live PowerShell E2E against Render + MongoDB Atlas | **PASS** — Donor listing -> NGO match (`MatchScore=89.0`, `DistanceKm=0.1`) -> Atomic `RESERVED` + `409 Conflict` lock -> Volunteer `ASSIGNED` -> Single-use QR handover (`SB-DONOR_HANDOVER-687641E5` -> `COLLECTED`) -> NGO delivery confirm (`CONFIRMED`, Donation `COMPLETED`) -> Analytics updated (`Total=9`, `Completed=2`, `Meals=140`, `Kg=63.0`, `CO2e=157.5`). |
| **Browser Screenshot Automation** | `browser` subagent (`chrome_devtools` MCP) | **BLOCKED (0 screenshots captured)** — Chrome remote debugging (`C:\Users\User\AppData\Local\Google\Chrome\User Data\DevToolsActivePort`) was unavailable on this host; capture checklist placed in `submission/screenshots/CAPTURE_GUIDE.md`. |

---

## 14. Live Website URL

- **Public Cloud Website (Vercel):** [`https://share-one-pearl.vercel.app`](https://share-one-pearl.vercel.app/)
- **Local Development URL:** `http://127.0.0.1:5173`

---

## 15. GitHub Repository URL

- **Repository:** [`https://github.com/sathiyanarayanan-2008/share.git`](https://github.com/sathiyanarayanan-2008/share.git)
- **Deployed Branch:** `main` (includes Render Docker fix `293dc6b` and `.gitignore` + `DatabaseSeeder.java` fix `90c0459`)

---

## 16. Backend API URL

- **Public Cloud API (Render):** [`https://sharebite-backend-fvhf.onrender.com`](https://sharebite-backend-fvhf.onrender.com) (Health check: `/api/health`, connected to MongoDB Atlas `Cluster0`)
- **Local Development API:** `http://localhost:8080`

---

## 17. Restricted Demo Account Details (Fictional Judge Personas)

All restricted judge demo accounts use password: `Password123!`

| Role | Email | Status | Dashboard Route |
| :--- | :--- | :--- | :--- |
| **DONOR** | `donor@sharebite.demo` | `VERIFIED` | `/donor` |
| **NGO** | `ngo@sharebite.demo` | `VERIFIED` | `/ngo` |
| **VOLUNTEER** | `volunteer@sharebite.demo` | `VERIFIED` | `/volunteer` |
| **NGO (Pending)** | `shelter@sharebite.demo` | `PENDING` | `/ngo` *(Demonstrates verification lock)* |
| **ADMIN** | `sathyaviji2008@gmail.com` | `VERIFIED` *(Exclusive Owner)* | `/admin` *(Password private; public 1-click admin demo disabled)* |

---

## 18. Existing Limitations, Remaining Tasks & Future Enhancements

### Remaining Pre-Submission Steps for Presenter
1. **Live Cloud Admin Password:** **Completed** (`sathyaviji2008@gmail.com` returned `setupRequired: false` on `/api/auth/setup-status`).
2. **Keep-Alive Ping for Asynchronous Judging (Optional $0 Setup):** The frontend now includes silent `/api/health` warmup, automatic cold-start retries, and a live `ServerWakeBanner`. For instant (<1s) first response if judging occurs unexpectedly, optionally add a free 10-minute UptimeRobot / cron-job.org monitor pinging `https://sharebite-backend-fvhf.onrender.com/api/health`.
3. **Screenshots Folder (`submission/screenshots/`):** Capture screenshots of the live site using `submission/screenshots/CAPTURE_GUIDE.md` while browsing `https://share-one-pearl.vercel.app` if your submission form requests image files.
4. **Email OTP Requires SMTP Credentials:** Without `MAIL_USERNAME` and `MAIL_PASSWORD` configured on Render, **Forgot Password** uses the **Backup Recovery Key (`SB-REC-...`)** instead of sending email OTPs.

### Future Enhancements
- Live camera QR scanner in browser (`html5-qrcode`) alongside manual backup code entry.
- WebSocket push notifications and route batching for multi-pickup volunteer runs.
- Automated cold-chain IoT temperature log attachments at pickup and delivery.

---

## 19. Expected Social & Environmental Impact

Within the application's analytics engine (`AdminService.java`), impact is calculated transparently from verified `PICKED_UP` and `COMPLETED` donations:
- **Meals Rescued:** Sum of `estimatedServings` across rescued batches.
- **Food Waste Diverted (kg):** Uses actual weight when unit is `kg`, or estimates `~0.45 kg` per meal portion.
- **Avoided Emissions ($CO_2e$):** Uses the FAO food-waste emissions benchmark of `~2.5 kg CO2e` avoided per `1 kg` of edible food diverted from landfills.

*(In live cloud verification on `sharebite-backend-fvhf.onrender.com` + MongoDB Atlas, seeded + verified end-to-end test rescues totaled `140` meals rescued, `63.0 kg` food diverted, and `157.5 kg CO2e` avoided. Real-world cumulative impact scales with commercial donor onboarding after hackathon evaluation.)*

---

## 20. Three-Minute Live Demonstration Workflow & Video Script

- **0:00 – 0:30 | Problem & Landing Radar (`/`):**
  Open Landing Page -> Highlight live public metrics, Food Safety Facilitation Notice, and interactive OpenStreetMap radar with radius filtering (`All` / `5 km`) and preset/GPS location controls.
- **0:30 – 1:10 | Donor Creates Surplus Batch (`/donor`):**
  Click Role Switcher -> **Donor** -> Open **New Food Listing** -> Type address in **SmartAddressInput** (showing Photon autocomplete + live Open-Meteo ambient weather alert) -> Enter 25 servings, storage temperature, allergens, and 3-hour cutoff -> Publish (`AVAILABLE`).
- **1:10 – 1:50 | NGO Matching, Safety Checklist & Atomic Lock (`/ngo`):**
  Switch to **NGO** -> Click **Why this match?** on the new donation to show the deterministic `45% / 30% / 25%` formula breakdown -> Click **Reserve & Inspect** -> Check all 3 boxes in `FoodSafetyModal` -> Confirm (`RESERVED`, atomic MongoDB lock).
- **1:50 – 2:30 | Volunteer Dispatch & Single-Use QR Handover (`/volunteer` & `/donor`):**
  Switch to **Volunteer** -> Accept pickup run -> Switch to **Donor** -> Click **Issue Handover QR Token** (show QR code + 20-min timer) -> Switch to **Volunteer** -> Paste/verify token -> Status moves to `COLLECTED` and server wipes token hash.
- **2:30 – 3:00 | NGO Delivery Confirmation, Security & Analytics (`/ngo`, `/login`, `/`):**
  Switch to **NGO** -> Confirm receipt on site (`COMPLETED`) -> Show updated impact counters on Landing Page -> Briefly note owner-locked Admin portal (`sathyaviji2008@gmail.com`) with Create Password + Forgot Password recovery controls.
