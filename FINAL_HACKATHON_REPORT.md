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
- Role-based JWT authentication (`DONOR`, `NGO`, `VOLUNTEER`, `ADMIN`) with BCrypt password hashing (`AuthService.java`).
- Exclusive single-owner Admin lock (`ADMIN_EMAIL`), first-time **Create Password** setup (`POST /api/auth/setup-password`), and **Forgot Password** reset via 6-digit SMTP OTP or one-time Backup Recovery Key (`SB-REC-...`) (`AuthController.java`, `LoginPage.tsx`).
- Full donation lifecycle CRUD with state transition guards: `AVAILABLE -> RESERVED -> PICKED_UP -> COMPLETED` (plus `CANCELLED` before pickup) (`DonationService.java`).
- Atomic reservation locking (`ClaimService.java`) and IDOR protection preventing competitor NGOs or unassigned couriers from altering missions (`IdorAuthorizationAuditTest.java`).
- Deterministic weighted matching engine (`MatchingService.java`) with transparent client UI (`MatchingExplainerModal.tsx`).
- Interactive Leaflet + OpenStreetMap map (`MapView.tsx`) with custom SVG pins, popups, GPS location detection, fallback presets (`Chennai`, `NYC`), and radius filters (`All`, `2`, `5`, `10`, `20 km`).
- Smart address autocomplete via **Photon by Komoot** (`SmartAddressInput.tsx`) and live ambient heat/rain cold-chain advisories via **Open-Meteo** (`freeApiService.ts`).
- Single-use SHA-256 QR handover code generation (`QrModal.tsx`) and verification (`PickupService.java`).
- Optional server-side Gemini Food Safety Advisory proxy (`ExternalApiProxyController.java`) with deterministic rule fallback when `GEMINI_API_KEY` is omitted.
- Admin governance desk (`AdminDashboard.tsx`): NGO registration verification (`PENDING -> VERIFIED / REJECTED`), incident/safety report resolution, donation oversight, and 50-event platform audit trail.
- Live public aggregate analytics endpoint (`GET /api/donations/public/analytics`) and MongoDB ping health check (`GET /api/health`).

### B. Proposed Future Enhancements (Not Yet Implemented)
- Cloud deployment activation on **MongoDB Atlas + Render + Vercel** (configurations are prepared, live cloud provisioning awaits user account login).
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
  - Uses browser `navigator.geolocation.getCurrentPosition` (HTTPS / localhost secure context) and degrades gracefully on permission denial/timeout to transparent preset fallback coordinates (`CHENNAI_FALLBACK [13.0827, 80.2707]` and `NYC_FALLBACK [40.7250, -73.9950]`).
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
| **Backend Unit & Integration Tests** | `cd server; .\mvnw.cmd test package -B` | **PASS (23/23 tests, 0 failures, 0 errors, 0 skipped)** across `AuthControllerTest` (6), `ConcurrencyStressIntegrationTest` (1: 20 simultaneous threads -> 1 success + 19 `409 Conflict`), `DonationConcurrencyClaimTest` (2), `DonationStateTransitionTest` (4), `HandoverTokenSecurityAuditTest` (2), `IdorAuthorizationAuditTest` (2), `MatchingServiceTest` (3), `SecurityPermissionTest` (3). |
| **Frontend Unit Tests** | `cd client; npx vitest run --reporter=verbose` | **PASS (12/12 tests across 3 files)** — `matching.test.ts` (3), `geo.test.ts` (6), `freeApi.test.ts` (3). |
| **Production Builds** | `tsc && vite build` & `spring-boot:repackage` | **PASS** — Compiled `client/dist/` bundle and `server/target/sharebite-server-1.0.0-SNAPSHOT.jar`. |
| **Live Local Stack Health** | `GET http://localhost:8080/api/health` | **PASS (`HTTP 200`)** — `{"status":"UP","application":"ShareBite API","database":"UP","databaseName":"sharebite"}`. |
| **End-to-End API Workflow** | Live PowerShell E2E against `localhost:8080` + MongoDB | **PASS** — Donor registration -> Donation created -> NGO match (`MatchScore=89.0`, `DistanceKm=0.1`) -> Atomic claim (`RESERVED`) -> Volunteer pickup (`ASSIGNED`) -> QR handover (`SB-DONOR_HANDOVER-CD344102` -> `COLLECTED`) -> NGO delivery confirm (`CONFIRMED`) -> Analytics updated (`CompletedDonations=4`, `MealsRescued=250`, `KgDiverted=112.5`, `CO2eAvoided=281.3`). |
| **Admin Lock & Recovery** | `GET /api/auth/setup-status?email=sathyaviji2008@gmail.com` & legacy login test | **PASS** — Legacy `admin@sharebite.demo` blocked (`403`), owner `sathyaviji2008@gmail.com` completed Create Password (`setupRequired: false`) and signed into `/admin`. |
| **Browser Screenshot Automation** | `browser` subagent (`chrome_devtools` MCP) | **BLOCKED (0 screenshots captured)** — Chrome remote debugging (`C:\Users\User\AppData\Local\Google\Chrome\User Data\DevToolsActivePort`) was unavailable on this host; capture checklist placed in `submission/screenshots/CAPTURE_GUIDE.md`. |

---

## 14. Live Website URL

- **Public Cloud URL:** *Not yet deployed publicly* (Vercel configuration ready in `client/vercel.json`; requires your Vercel account connection).
- **Local Verified URL:** `http://127.0.0.1:5173` (active on local machine).

---

## 15. GitHub Repository URL

- **Repository:** `https://github.com/sathiyanarayanan-2008/share.git`
- **Sync Note:** Remote `origin/main` is currently at commit `30959c2`. Local `main` contains 3 additional deployment/security commits (`4924d2f`, `e6f26db`, `1523a7f`) awaiting your authorization to run `git push origin main`.

---

## 16. Backend API URL

- **Public Cloud API URL:** *Not yet deployed publicly* (Render Docker blueprint ready in `render.yaml` + `server/Dockerfile`; health check `/api/health`).
- **Local Verified API URL:** `http://localhost:8080` (connected to local MongoDB `127.0.0.1:27017/sharebite`).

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

## 18. Existing Limitations, Remaining Deployment Issues & Future Enhancements

### Remaining Issues Requiring User Action
1. **Cloud Deployment Pending:** MongoDB Atlas M0 cluster, Render Web Service, and Vercel deployment require your personal cloud logins, plus pushing local `main` commits (`git push origin main`).
2. **Screenshots Folder Empty (`submission/screenshots/`):** Automated screenshot capture via Chrome DevTools failed (`DevToolsActivePort` missing). Follow `submission/screenshots/CAPTURE_GUIDE.md` to save the 9 live browser screenshots before final submission.
3. **Render Cold Starts (Free Tier):** Render's free web service sleeps after 15 minutes of inactivity; the first API call after idle wakes up in ~30–50 seconds.
4. **Email OTP Requires SMTP Credentials:** Without `MAIL_USERNAME` and `MAIL_PASSWORD` configured, **Forgot Password** uses the **Backup Recovery Key (`SB-REC-...`)** instead of sending email OTPs.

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

*(In local seeded + verified end-to-end tests, 4 completed + 2 in-transit test batches accounted for `250` meals rescued, `112.5 kg` food diverted, and `281.3 kg CO2e` avoided. Live production impact depends on real commercial donor adoption after public launch.)*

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
