# ADR-004: Move to a maintained Spring Boot release

Status: accepted and tested in Phase 2.

## Context

Spring Boot 3.5.16 was the last available open-source patch of the original 3.5 release line. The Phase 1 component scan retained three Spring Framework advisory matches, even though the affected view-rendering functions were absent from the application. A production-oriented academic project needs a maintained baseline without paid support.

## Decision

Use Spring Boot 4.1.4, released December 17, 2026, which belongs to an actively maintained release line. Boot 4.0.11 has already ended open-source support. Boot 4.2.1 is also available; the 4.1 maintenance line is selected to limit the feature-version jump while providing current framework security fixes. Keep Java 21 and MySQL. Remove previous dependency overrides where the new BOM supplies maintained versions.

Use Spring MVC with Jackson 3 for HTTP JSON, Springdoc 3.2.1 for Boot 4 OpenAPI, JJWT 0.13.0 with BOM-managed Jackson 2 used only by its JWT adapter, and Cloudinary HTTP5 2.6.0 for the maintained Java provider adapter. ArchUnit 1.5.1 is test-only and checks package boundaries.

The resolved versions include Spring Framework 7.0.12, Spring Security 7.1.4, Hibernate 7.4.18.Final, Tomcat 11.0.30, Jackson 3.1.9, Jackson 2.21.9 and MySQL Connector/J 26.10.0.

## Compatibility and trade-offs

The upgrade changes the Servlet/Jakarta, Spring Security, Hibernate and JSON ecosystem. Existing access-token claims continue to use HS256, issuer and audience; session authorization remains database-backed. All previous authentication regression tests and new API contracts were exercised on Java 21 and an isolated MySQL 8.4.13 instance. The executable JAR retains external configuration exclusions.

The existing configured database has not been migrated or validated against Hibernate 7. Phase 3 owns the reviewed migration and legacy schema compatibility. A zero-match OSV scan is a version-based inventory at a point in time, not a guarantee against unpublished or host vulnerabilities.

Sources: [Spring Boot 4.1.4 release](https://spring.io/blog/2026/12/17/spring-boot-4-1-4-available-now/), [Boot 4 migration guide](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide), [Springdoc compatibility](https://springdoc.org/), [JJWT releases](https://github.com/jwtk/jjwt/releases), [Cloudinary SDK](https://github.com/cloudinary/cloudinary_java), [ArchUnit user guide](https://www.archunit.org/userguide/html/000_Index.html).
