# Ecommerce Platform engineering rules

Preserve repository history and user work. Inspect status before editing. Use the dedicated development branch. The project owner authorizes a commit and GitHub push after each verified phase. Push the development branch to origin and verify the remote commit; never force-push, merge, rewrite history or deploy without separate authorization. Never disclose secrets, overwrite existing databases, or use paid infrastructure without approval.

Work sequentially through docs/project/ROADMAP.md. Stop at each phase approval gate. Update IMPLEMENTATION_STATUS.md and the issue register with task IDs, priority, dependencies, acceptance criteria, verification and limitations. A task is complete only when its criteria are verified. Phase 0 permits audit documentation only.

Use Java 21, Spring Boot, Maven and MySQL. Prefer a domain-oriented modular monolith with pragmatic SOLID, constructor injection, explicit transactions, immutable DTOs and appropriate database constraints. Use decimal money and preserve order history. Introduce infrastructure or patterns only to solve documented requirements. Verify dependency compatibility, advisories and maintenance before upgrading; justify major upgrades.

Use meaningful names, focused methods, consistent Java conventions, and clear domain boundaries. Remove obsolete comments, dead code, unused imports and dependencies as part of relevant implementation. Avoid explanatory inline comments, decorative separators, redundant JavaDoc, TODO placeholders in completed features, warning suppression and AI signatures. Keep architectural explanations in Markdown. Preserve legal notices and correctness-critical comments.

Validate requests and authorize resources; never serialize persistence entities containing sensitive fields. Externalize secrets, avoid sensitive logging, use secure token storage and lifecycle rules. Preserve consistency across concurrent transactions and retries. Verify with JUnit, Mockito, MockMvc, security tests and real MySQL integration tests where applicable. Target meaningful 80% coverage of critical business logic measured by JaCoCo. Report actual results and blockers.

Keep technical documentation, source, API contracts and Git messages in English. Communicate with the project owner in Egyptian Arabic. Do not start frontend implementation without explicit approval.
