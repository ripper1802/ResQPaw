# ResQPaw

A responsive pet-rescue landing page and account-creation starter built with Java 25 LTS, Spring Boot, Thymeleaf, and SQLite.

## Run locally

Install Java 25 or newer and Maven, then run:

```bash
mvn spring-boot:run
```

Open [http://localhost:8080](http://localhost:8080). Account records are stored in `./data/resqpaw.db` using SQLite; the database is created automatically the first time the application starts. Passwords are stored as BCrypt hashes, never as plain text. Open the database file with any SQLite client to inspect or manage its contents.

## Account roles

Accounts created through registration receive the `USER` role. To create the initial `SUPERADMIN`, set both `SUPERADMIN_EMAIL` and `SUPERADMIN_PASSWORD` in the environment before starting the application. The password must be at least 12 characters and at most 72 UTF-8 bytes. The application stores only its BCrypt hash and does not reset an existing superadmin's password on restart.

For a local macOS/Linux terminal, set the email, enter the password without displaying it, then start the app:

```bash
export SUPERADMIN_EMAIL="admin@example.com"
read -s SUPERADMIN_PASSWORD
export SUPERADMIN_PASSWORD
mvn spring-boot:run
```

If neither variable is set, no superadmin is created. If only one is set, startup fails with an explanatory error. If the configured email already belongs to a regular user, startup also fails rather than silently granting that account elevated access. Keep the superadmin password out of source control and configure it through your local environment or secret manager.

Sign in at `/login`. Superadmins are redirected to an overview dashboard with account totals and the registered-account list. Newly registered users are signed in automatically and sent to their user dashboard, where they can update their name, email, and password. Saving profile changes requires the current password. The dashboards are restricted by the account's role.

## What's included

- Responsive landing page with featured pets and adoption-focused calls to action.
- Validated account-creation form with duplicate-email handling.
- Persistent SQLite account storage and BCrypt password hashing.
- Spring Security CSRF protection for form submissions.

The featured pet profiles and photos are illustrative starter content. Photos are loaded from Unsplash and require an internet connection.
