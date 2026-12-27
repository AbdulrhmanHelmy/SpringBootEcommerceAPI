# Phase 1 local security configuration

Use external configuration. The pre-existing ignored src/main/resources/application.properties was moved to config/application.properties, which Spring Boot reads externally from the project working directory. Datasource connection settings and integration credentials were retained; a new random signing key was generated, mail/SQL debugging was disabled and Hibernate schema handling was set to validate to protect existing data. Values are intentionally absent from documentation. The Maven build excludes conventional primary application configuration files from packaged resources. Use config/application.example.properties as a starting point for a new environment.

| Setting | Environment variable | Default / rule |
|---|---|---|
| ecommerce.security.jwt-secret | ECOMMERCE_SECURITY_JWT_SECRET | Required Base64, at least 32 cryptographically random bytes |
| ecommerce.security.access-seconds | ECOMMERCE_SECURITY_ACCESS_SECONDS | 900, accepted 60–900 |
| ecommerce.security.issuer | ECOMMERCE_SECURITY_ISSUER | ecommerce-api |
| ecommerce.security.refresh-days | ECOMMERCE_SECURITY_REFRESH_DAYS | 7, accepted 1–30 |
| ecommerce.security.allowed-origins | ECOMMERCE_SECURITY_ALLOWED_ORIGINS | Empty allowlist; comma-delimited exact origins |
| ecommerce.security.account-url | ECOMMERCE_SECURITY_ACCOUNT_URL | Optional HTTPS link without a query or fragment |

For a clean Windows development environment generate a per-process key (the command makes no output):

```powershell
$env:ECOMMERCE_SECURITY_JWT_SECRET = [Convert]::ToBase64String(
    [Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
```

Use a stable protected key per deployed environment. Rotate the compromised historical signing key and never reuse it. Rotation deliberately invalidates all access tokens signed by the previous key. All instances that belong to an environment must load the same current key. The application is not configured to serve multiple signing keys during rotation.

Keep mail debug, authentication debug and SQL parameter tracing off. Configure SMTP with TLS, appropriate sender credentials and finite connection/read/write timeouts. The account sender uses the configured SMTP username as the From address when present. Do not direct diagnostic tests to production SMTP or Cloudinary.

## Legacy schema handover

The security entities now require additive nullable columns: session.refresh_token_hash (unique 64-character hash), session.family_id, session.revoked_at, email_verification_token.token_hash (unique 64-character hash) and email_verification_token.purpose (string enum). User.email requires uniqueness. The old token columns are deliberately unused rather than reinterpreted as hashes. Existing rows without the new family/purpose cannot authenticate. New registration normalizes emails; review duplicate normalized emails and existing column limits before activating the unique constraint.

The test suite generated the new schema only in a disposable MySQL instance. The existing configured database has not been inspected or changed. Before upgrading an existing database, obtain a backup, inventory columns/constraints, reconcile duplicates with owner approval, apply the reviewed additive migration and verify it. Phase 3 will deliver Flyway and a legacy migration plan. Historical credential data in unused columns should be removed under the approved migration after the new flow has been verified. Until then use an isolated database for development and disable Hibernate automatic updates on databases containing real data.

## Phase 2 configuration update

Spring Boot 4.1.4 and Hibernate 7 are used. The external local and example profiles set open-in-view to false and multipart limits to 5 MiB per file and 6 MiB per request. The application independently checks the image size and dimensions. Console logging uses Logstash JSON with request correlation, without request bodies or credential values. Existing schema handling remains validate; the legacy database has not been inspected or changed during the upgrade. Phase 3 will establish a compatible reviewed migration.

### NileCircuit account mail

On Rimbra set ECOMMERCE_MAIL_PROVIDER=brevo, BREVO_API_KEY (secret), BREVO_SENDER_EMAIL (verified), BREVO_SENDER_NAME=NileCircuit and ECOMMERCE_SECURITY_ACCOUNT_URL=https://nile-circuit.vercel.app. Append /en for English routes. Remove legacy SMTP settings, keep HTTP wire logging off and disable click rewriting and open tracking through Brevo support before enabling live links. Redeploy and check /api/actuator/health/readiness. Local SMTP uses ECOMMERCE_MAIL_PROVIDER=smtp and the existing mail settings.
