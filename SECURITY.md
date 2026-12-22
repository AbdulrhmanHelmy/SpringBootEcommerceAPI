# Security

The current development branch implements short-lived JWTs backed by revocable database sessions, refresh rotation, email verification and password recovery. See [security model](docs/security/SECURITY_MODEL.md), [security configuration](docs/deployment/SECURITY_CONFIGURATION.md), and [dependency review](docs/security/DEPENDENCY_REVIEW.md).

The signing key in the original repository history is compromised. Replace it in any deployed environment and invalidate legacy sessions. Keep runtime configuration outside the packaged JAR and never include credentials, bearer tokens, password hashes or verification codes in reports. Existing database migration and external SMTP/provider verification remain deployment prerequisites. Phase 2 moved to maintained Spring Boot 4.1.4 and reviewed the resolved dependency graph; see [Phase 2 dependency review](docs/security/PHASE_2_DEPENDENCY_REVIEW.md). The baseline is under development and has not been deployed.

Report vulnerabilities privately to the repository owner.
