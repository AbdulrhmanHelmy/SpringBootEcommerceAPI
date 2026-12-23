# Phase 2 dependency advisory inventory

Snapshot: 2026-12-22. Maven dependency:tree resolved 153 unique Maven JAR coordinates. OSV returned 153 result entries. 0 components matched 0 component/advisory pairs. No coordinate matched a published OSV record in the returned results. This does not cover unpublished vulnerabilities, the host, build-plugin dependencies or other advisory databases.

Phase 0: 132 coordinates and 84 component/advisory matches. Phase 1: 130 coordinates and three matches.

Spring Boot 4.1.4, Spring Framework 7.0.12 and Spring Security 7.1.4 replace the out-of-support OSS 3.5 baseline. Previous manually pinned Jackson/Tomcat/Log4j/Commons Lang dependencies were replaced with the maintained Boot BOM versions. Springdoc 3.2.1, Cloudinary HTTP5 2.6.0 and JJWT 0.13.0 were validated through compile and regression tests; ArchUnit is confined to tests. See [ADR-004](../decisions/ADR-004-supported-spring-release.md) for versions, release-maintenance evidence, and compatibility reasoning. No third-party infrastructure was acquired.
