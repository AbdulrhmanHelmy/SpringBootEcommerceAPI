# Phase 0 current state

## Repository and baseline

Existing origin is AbdulrhmanHelmy/SpringBootEcommerceAPI. Six commits start at be1e7c4 (catalog and Cloudinary), followed by 24d29d7 (authentication), 45c9c51 (cart), 3233a9c (favourites, coupons and orders), 751476c (payment), and HEAD 276d97b (payment/coupon changes). Original local master tracks origin/main. The audit branch is codex/backend-v2 at the same HEAD. Three pre-existing modifications were present in ControllerAspect.java, PaymentController.java and PaymentServiceImpl.java. Audit findings describe the working tree, including those changes.

Git required a per-command safe.directory argument due to Windows ownership mismatch. The tracked application contains 78 main Java files, one context test, Maven wrapper, POM and generated starter HELP.md. No tracked application configuration, schema migration, CI, Docker or business tests exist. The ignored local application.properties is present and uses /api context path, Hibernate update, SQL logging and mail debug. Values for credentials are deliberately omitted.

## Structure and workflows

```mermaid
flowchart LR
  Client --> Security
  Security --> Controllers
  Controllers --> Services
  Controllers --> Repositories
  Services --> Repositories
  Services --> Mail
  Services --> Cloudinary
  Repositories --> MySQL
```

Packages are organized by technical layer (Controller, Service, Model, Repository, DTO, Util, Security and Config). ControllerAspect wraps controller calls and returns generic error responses. Services are partly domain grouped; several controllers query repositories directly. The current system is a single deployable application. Catalog images rely on Cloudinary; account verification relies on SMTP; payment is local demonstration scaffolding.

Reviewed controller mappings, services and interfaces, models and enums, DTOs, repositories, exception and response classes, security, configuration, entry point, POM, wrapper metadata, ignore rules, starter documentation and test. Findings are static unless explicitly identified as executed.

## Build baseline

Observed Java 21.0.13.1. Standalone Maven, Docker and mysql CLI are absent from PATH. Maven wrapper 3.9.11 downloaded dependencies successfully. On Windows run:

```powershell
./mvnw.cmd -B -DskipTests clean package
```

Result: BUILD SUCCESS; 78 production sources and one test source compiled, executable JAR generated. Test execution was skipped by this command. Compiler reported deprecated API in SecurityConfig and unchecked operations in ImageService. Maven warned that TestNG uses RELEASE; this resolved to 7.13.0 during the build and is not reproducible by version declaration alone.

The application properties file is ignored, so a clean clone cannot reproduce runtime configuration without obtaining or supplying settings. Required keys include datasource URL, username, password, CLOUDINARY_URL, mail host, port and credentials. Use dummy integrations and a dedicated disposable MySQL database; set ddl-auto to none for diagnostic runs until an explicit schema strategy is available.

## Executed test baseline

The only test is ECommerceApiApplicationTests.contextLoads. Executed ./mvnw.cmd -B test with isolated environment overrides: datasource pointing to 127.0.0.1:1, dummy credentials/integration configuration, ddl-auto=none and mail debug disabled. This intentionally prevents connections to the existing configured database or external providers. Result: BUILD SUCCESS, 1 test, 0 failures, 0 errors, 0 skipped. Hibernate emitted a JDBC connection refused warning; the explicitly configured dialect allows the context to start without database connectivity. Therefore this is only a context bootstrap result; no actual MySQL schema, repository operation, endpoint, integration or business invariant was tested.

Dependency inventory from the executable JAR confirms Spring Security 6.5.3, Spring Framework 6.2.10, Hibernate 6.6.26.Final, MySQL Connector/J 9.4.0, Tomcat 10.1.44, Jackson 2.19.2, Apache HttpClient 4.5.13, Cloudinary 1.39.0, JJWT 0.11.5 and TestNG 7.13.0. Maven dependency tree and OSV component scan succeeded; see DEPENDENCY_AUDIT.md for version matches and scan scope.
