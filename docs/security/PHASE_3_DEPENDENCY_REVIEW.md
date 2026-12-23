# Phase 3 dependency advisory inventory

Snapshot: 2026-12-23. Maven resolved 171 unique JAR coordinates across compile, runtime and test scopes. OSV querybatch returned no affected components. This is a point-in-time inventory of public advisories for the resolved coordinates.

Spring Boot 4.1.4 manages Flyway 12.4.0, the MySQL support module and Testcontainers 2.0.5. Flyway owns schema migrations at runtime. Testcontainers and Docker client dependencies are restricted to the test classpath. The prior Spring Boot baseline and Java 21 are retained.
