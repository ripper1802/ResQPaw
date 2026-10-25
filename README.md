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

- **Citizen / Community Resident** — submit GPS-tagged incident reports with optional photos, track dispatch progress, browse available shelter animals by compatibility, and send adoption or fostering inquiries.
- **Animal Control Field Unit / Responder** — review incident alerts, sort by distance from a permitted device location or entered coordinates, view reporter and map details, and advance dispatch statuses.
- **Shelter Administrator / Municipal Veterinary Personnel** — record intakes and medical histories, manage quarantine and adoption availability, track capacity and length of stay, and review placement requests.
- **Partner Animal Welfare Organization** — propose joint rescue and spay/neuter programs, follow program progress, and view shared incident and shelter information.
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

Sign in at `/login`; each account is redirected to its role-specific dashboard. New Citizens are signed in automatically. Citizen profile changes require the current password. Dashboard routes are restricted by role, and public registration cannot grant staff permissions. Existing SQLite account data is preserved when the application migrates the legacy role constraint.

Authenticated sessions expire after 30 minutes without activity. Any request to the application refreshes the inactivity timer; after expiration, users must sign in again.

The shelter capacity defaults to 100 animals in care and can be changed with `resqpaw.shelter.capacity`. Incident photos are limited to 5 MB and stored with their report. Browser GPS features require location permission and a secure context such as localhost or HTTPS.

## What's included

- Responsive landing page with featured pets and adoption-focused calls to action.
- Validated account-creation form with duplicate-email handling.
- Persistent SQLite account storage and BCrypt password hashing.
- Role-specific citizen, responder, shelter, partner, and system administrator dashboards with persistent rescue workflows.
- GPS and optional photo incident reports, proximity sorting, dispatch status updates, shelter intake and medical tracking, compatibility-based adoption/foster inquiries, and partner program coordination.
- Shelter capacity and length-of-stay metrics, administrator reporting, and an audit trail for role changes.
- Spring Security CSRF protection for form submissions.

The featured pet profiles and photos are illustrative starter content. Photos are loaded from Unsplash and require an internet connection.
