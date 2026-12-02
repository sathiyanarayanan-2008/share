# ShareBite Screenshot Capture Checklist

Automated Chrome DevTools screenshot capture was blocked on this machine because Chrome remote debugging (`DevToolsActivePort`) was disabled.
While the local app is running (`http://127.0.0.1:5173`), capture and save these 9 screenshots into this folder (`submission/screenshots/`):

1. `01_landing_page.png` — `http://127.0.0.1:5173/` (Hero + Impact cards + Demo Launchpad)
2. `02_donation_map.png` — `http://127.0.0.1:5173/` scrolled to Live Food Surplus Radar with an open marker popup & radius circle
3. `03_donor_dashboard.png` — Sign in via Role Switcher -> Donor (`/donor`)
4. `04_qr_verification.png` — On Donor dashboard, click "Issue Handover QR Token" to capture `QrModal`
5. `05_ngo_dashboard.png` — Role Switcher -> NGO (`/ngo`) showing deterministic match scores & Food Safety Modal
6. `06_volunteer_dashboard.png` — Role Switcher -> Volunteer (`/volunteer`) showing active pickup runs & verification box
7. `07_admin_dashboard.png` — Sign in on `/login` as `sathyaviji2008@gmail.com` -> Admin Oversight (`/admin`)
8. `08_impact_analytics.png` — Admin Overview tab or Landing Page impact stat cards after completing a delivery
9. `09_mobile_responsive.png` — Open Chrome DevTools Device Toolbar (`390x844` iPhone 12/14 view) on `/` and `/ngo`

Tip (Windows): Press `Win + Shift + S` or use Chrome DevTools (`Ctrl+Shift+P` -> `Capture full size screenshot`) to save crisp PNGs.
