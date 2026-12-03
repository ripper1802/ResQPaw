# ResQPaw

A responsive pet-rescue application built with Java 17, Spring Boot, Thymeleaf, and SQLite.

## Run locally

Install Java 17 or newer and Maven, then run:

```bash
mvn spring-boot:run
```

Open [http://localhost:8080](http://localhost:8080). Account records are stored in `./data/resqpaw.db` using SQLite; the database is created automatically the first time the application starts. Passwords are stored as BCrypt hashes, never as plain text. Open the database file with any SQLite client to inspect or manage its contents.

## Account roles

Public registration creates a Citizen / Community Resident account (`USER`). Staff and partner roles cannot be self-selected: a system administrator can create those accounts directly from the **Staff and partner onboarding** form or assign a role to an existing account. The creation form excludes Citizen; system administrators may also create additional system administrator accounts. The available roles are:

- **Citizen / Community Resident** — submit GPS-tagged stray, abuse, injury, and bite reports with urgency and optional photo/video evidence; track incident and adoption histories; manage lost/found listings; save pet preferences; submit screened adoption/foster applications and propose meet-and-greet times; and join community discussions.
- **Animal Control Field Unit / Responder** — receive partner deployments from a persistent FIFO queue with a partner-assigned shelter or clinic destination, accept or decline assigned missions, view reporter and interactive map details, record field triage, and log handover details.
- **Shelter Administrator / Municipal Veterinary Personnel** — record identified intakes with microchip IDs and photos; document custody notes, local-policy hold dates, quarantine, medical and daily-care history, location, and responsible staff; track capacity and outcomes; and process placements with a signed agreement reference.
- **Partner Animal Welfare Organization** — receive incident reports, deploy the next available responder in queue, monitor deployment decisions, schedule joint programs, outreach, and adoption drives; manage partner-verified foster homes and cleared-animal placements; onboard volunteers; publish announcements; and share resource offers and needs across agencies.
- **System Administrator** (`SUPERADMIN`) — assign roles, review the role-change audit trail, and monitor incident, response-time, adoption, and shelter-capacity metrics.

To create the initial `SUPERADMIN`, set both `SUPERADMIN_EMAIL` and `SUPERADMIN_PASSWORD` in the environment before starting the application. The password must be at least 12 characters and at most 72 UTF-8 bytes. The application stores only its BCrypt hash and does not reset an existing superadmin's password on restart.

For a local macOS/Linux terminal, set the email, enter the password without displaying it, then start the app:

```bash
export SUPERADMIN_EMAIL="admin@example.com"
read -s SUPERADMIN_PASSWORD
export SUPERADMIN_PASSWORD
mvn spring-boot:run
```

If neither variable is set, no superadmin is created. If only one is set, startup fails with an explanatory error. If the configured email already belongs to a regular user, startup also fails rather than silently granting that account elevated access. Keep the superadmin password out of source control and configure it through your local environment or secret manager.

Sign in at `/login`; each account is redirected to its role-specific dashboard. New Citizens are signed in automatically. Every account can upload a PNG or JPEG profile picture from its dashboard; images are normalized to square thumbnails, and accounts without an upload use a default avatar. Citizens can update their profile, and all account roles can update their display name from account settings; name changes require the current password. Dashboard routes are restricted by role, and public registration cannot grant staff permissions. Existing SQLite account data is preserved when the application migrates the legacy role constraint.

Authenticated sessions expire after 30 minutes without activity. Any request to the application refreshes the inactivity timer; after expiration, users must sign in again.

The shelter capacity defaults to 100 animals in care and can be changed with `resqpaw.shelter.capacity`. Shelter dashboards only allow changes to animals assigned to that shelter; unassigned legacy records remain visible as read-only. Staff enter legal-hold dates according to their local requirements; the application does not assume a statutory hold period. Shelter intake photos, incident photos/videos, and lost/found pet photos are limited to 5 MB each and stored with their records. Lost/found listings show the contact email explicitly entered by the poster. Browser GPS features require location permission and a secure context such as localhost or HTTPS.

The citizen incident-location picker uses OpenStreetMap tiles and place search, with no API key required. Users can search for a place, choose a point on the map, or use their device's current location; a link opens the selected point in Google Maps. The browser sends search queries or coordinates to OpenStreetMap's public geocoding service. Its public service has usage limits, so for high-traffic production deployments use a provider or hosted geocoder appropriate to your expected traffic.

## What's included

- Responsive landing page with featured pets and adoption-focused calls to action.
- Validated account-creation form with duplicate-email handling and optional pet-matching preferences.
- Persistent SQLite account storage and BCrypt password hashing.
- Role-specific citizen, responder, shelter, partner, and system administrator dashboards with persistent rescue workflows.
- GPS-tagged incident reports with urgency and optional photo/video evidence, dispatch status history, lost/found pet listings with search and reunion updates, and categorized community discussions with replies.
- Persistent FIFO responder queue rotation, partner-controlled incident assignment and shelter/clinic destination, responder acceptance/decline tracking, field triage photos and notes, and timestamped handover records.
- Preference-ranked pet recommendations, compatibility filtering, adoption/foster screening forms, meet-and-greet proposals and scheduling, and application-stage history.
- Shelter intake identifiers and photos, quarantine/legal-hold checks, attributed medical and daily-care logs, per-shelter inventory, placement agreement references, outcome tracking, partner foster, volunteer, outreach, and aid-pooling workflows, capacity reporting, and administrator role-audit history. Foster verification is partner-managed and does not represent ResQPaw accreditation.
- Spring Security CSRF protection for form submissions.

The featured pet profiles and photos are illustrative starter content. Photos are loaded from Unsplash and require an internet connection.

The community forum currently supports resident discussions and replies. Veterinary-question topics are peer discussions, not credential-verified veterinary advice; urgent animal or human health concerns should be directed to appropriate local professionals.
