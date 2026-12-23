# Phase 6 report — Comprehensive testing

Phase 6 attaches JaCoCo to the normal test lifecycle, generates application-wide line/branch/instruction/method coverage, and introduces the `coverage` verification profile with an 80% line, instruction and branch gate. Coverage is based on an actual clean execution of the complete unit, architecture, HTTP and real-MySQL integration suite.

The original test suite already achieved 89.26% line coverage. Additional tests exercise the underlying domain rules and security boundary conditions, complete the fulfillment state matrix, verify real concurrent customer operations, reject invalid stock and checkout state, and verify concrete database and external-provider failure behavior. The tests uncovered and drove fixes to checkout CORS, sub-cent negative values, image cleanup compensation and COD fulfillment eligibility.

The final 141 discovered tests included 137 passes, no failures or errors, and four Docker-only skips whose local equivalents passed. The JaCoCo report measured 95.70% line, 95.68% instruction, 85.54% branch and 94.40% method coverage. All three enforced coverage thresholds passed.

The [test report](../testing/PHASE_6_TEST_REPORT.md) contains the reproducible command, actual coverage evidence and execution results. No application credentials or live application database were used. The remaining phases are operations, integration and release.
