# Phase 1 dependency advisory inventory

Snapshot: 2026-12-22. Maven dependency:tree resolved 130 unique Maven JAR coordinates. OSV returned 130 result entries. 2 components matched 3 component/advisory pairs. Version matches require applicability and remediation review.

Phase 0: 132 coordinates, 20 affected components, 84 matches. After upgrading Boot to 3.5.16: 130 coordinates, seven affected components, 24 matches. The final scan additionally includes patched Jackson, Tomcat, Commons Lang and Log4j versions.

| Component | Version | Scope | Advisory IDs |
|---|---|---|---|
| org.springframework:spring-web | 6.2.19 | compile | [GHSA-549f-4rpc-3rw9](https://osv.dev/vulnerability/GHSA-549f-4rpc-3rw9) |
| org.springframework:spring-webmvc | 6.2.19 | compile | [GHSA-j9f9-w8pj-32f8](https://osv.dev/vulnerability/GHSA-j9f9-w8pj-32f8), [GHSA-pc63-qcmh-9cmg](https://osv.dev/vulnerability/GHSA-pc63-qcmh-9cmg) |

## Selection and applicability

Spring Boot 3.5.16 is the final OSS release of its release line and supports Java 21. It resolves Spring Security 6.5.11, outside the initial CVE-2025-41248 affected range. The project retains the original major release for the security refactor and overrides compatible dependency patch/minor versions via the Boot BOM: Jackson 2.21.7, Tomcat 10.1.62, Commons Lang 3.18.0 and Log4j 2.25.5. The test suite was executed with these versions. The unused dynamically versioned TestNG dependency was removed.

The remaining three advisories affect Spring Framework 6.2.19 at the component-version level. The current REST controllers do not render field-error HTML, stream MVC view fragments using SSE, or resolve XSLT views through wildcard mappings. Source inspection found no corresponding application use of those facilities. This is a static applicability assessment, not a clean component scan.

| Advisory | Current applicability |
|---|---|
| [CVE-2026-59281](https://spring.io/security/cve-2026-59281/) | No rendering of HTML-escaped binding error objects; neutral JSON errors are returned. |
| [CVE-2026-47890](https://spring.io/security/cve-2026-47890/) | No SSE view-fragment streaming endpoint. |
| [CVE-2026-47884](https://spring.io/security/cve-2026-47884/) | No XsltView or wildcard view rendering. |

The vendor lists the fixed Spring Framework 6.2.20 release as enterprise-only and 7.0.9 as the OSS fix. No commercial service was obtained. Re-evaluate the supported Spring Boot 4.x release line and compatible Springdoc/Jackson/JJWT versions in Phase 2 using an ADR and regression suite, before a public deployment. The 130-coordinate OSV scan does not cover build-plugin dependencies, host software, private advisory databases or unpublished vulnerabilities.

Sources: [Spring Boot 3.5.16 release and OSS support status](https://spring.io/blog/2026/06/25/spring-boot-3-5-16-available-now/), [Spring Boot system requirements](https://docs.spring.io/spring-boot/3.5/system-requirements.html), [Jackson release notes](https://github.com/FasterXML/jackson-core/blob/3.x/release-notes/VERSION-2.x), [Tomcat advisories](https://tomcat.apache.org/security-10), [Commons Lang releases](https://commons.apache.org/proper/commons-lang/changes.html), [Apache Logging advisories](https://logging.apache.org/security.html).
