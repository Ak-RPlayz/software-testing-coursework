# LO4: Test Suite Improvements

## Batch A: Diagnostic Instrumentation

### Identified Weakness

Eight mathematical mutants survived within the elapsed-time calculations of ShipmentRegistrationService.

Existing diagnostic tests verified event presence and ordering but did not validate the numerical timing values.

### Improvement

An additional test introduced controlled delays into archive, tariff lookup and database operations.

Assertions were added to verify reasonable elapsed-time ranges and consistency between individual processing stages and the total registration duration.

### Results

All 116 Maven regression tests passed.

All eight targeted mathematical mutants were killed without modifying the production implementation.

Mutation coverage increased from 76.04% to 84.38%, while mutation test strength increased from 85.88% to 95.29%.

The total number of generated mutants remained unchanged at 96, allowing a direct comparison.

### Evaluation

The improvement demonstrates that strengthening assertions can be more effective than increasing the number of tests indiscriminately.

A single targeted test eliminated eight surviving mutants and achieved the predefined mutation test strength target.

However, the test depends on real elapsed time and may be influenced by extreme scheduling delays. Injecting a controllable monotonic clock would provide a more deterministic alternative.

### Evidence

- ShipmentRegistrationExtendedTest.java
- evidence/LO4/batch-A-instrumentation/surefire-reports/
- evidence/LO4/batch-A-instrumentation/pit-reports/
- evidence/LO4/batch-A-instrumentation/jacoco/

## Batch B: Service Behaviour and Exception Handling

### Identified Weaknesses

Seven undetected mutants were associated with shipment deletion, missing resource handling, validation descriptions, exception attributes and HTTP error responses.

### Improvements

Nine additional tests were introduced across three test classes.

ShipmentQueryServiceTest verifies archive deletion, operation ordering, missing shipment handling and preservation of database records following archive deletion failures.

ManifestReaderTest verifies meaningful validation descriptions and preservation of the original violation list.

ProblemReportAdviceTest verifies HTTP 405, 415 and 500 responses, including protection against exposure of internal exception details.

### Regression and Mutation Results

All 125 Maven regression tests passed.

All seven targeted mutants were killed. The number of killed mutants increased from 81 to 88, while surviving mutants decreased from four to one and uncovered mutants decreased from 11 to seven.

Mutation coverage increased from 84.38% to 91.67%, and mutation test strength increased from 95.29% to 98.88%.

Both predefined mutation testing targets were exceeded.

### Evaluation

The additional tests strengthened assertions relating to archive deletion, missing resources, validation information and HTTP error responses.

The improvement was achieved without modifying the production implementation or excluding any mutants.

The results demonstrate that mutation-guided testing provides a systematic method for identifying assertion weaknesses and previously untested execution paths.

Only eight undetected mutants remain, primarily associated with application configuration.

### Evidence

- evidence/LO4/batch-B-service/surefire-reports/
- evidence/LO4/batch-B-service/jacoco/
- evidence/LO4/batch-B-service/pit-reports/

### Evidence

- ShipmentQueryServiceTest.java
- ManifestReaderTest.java
- ProblemReportAdviceTest.java
- evidence/LO4/batch-B-service/

## Batch C: Configuration and Repository Utilities

### Identified Weaknesses

Following Batch B, eight undetected mutants remained. These were associated with AWS client construction, tariff client configuration, clock configuration and archive key generation.

### Improvements

Seven additional tests were introduced across four test classes.

AwsClientsConfigTest verifies AWS client construction, region configuration and credential propagation.

TariffClientConfigTest verifies the configured service URL, connection timeout and read timeout.

ClockConfigTest verifies the creation of a functioning UTC system clock.

ManifestKeysTest verifies the expected archive key structure and differentiation between shipment and carrier identifiers.

### Results

All eight remaining mutants were killed.

Mutation coverage increased from 91.67% to 100%, while mutation test strength increased from 98.88% to 100%.

No surviving or uncovered mutants remained.

Instruction coverage reached 99.27%, line coverage reached 99.04%, and method coverage reached 99.05%.

### Evaluation

Configuration testing addressed weaknesses that were not exercised by integration tests using the in-memory profile.

The improvements demonstrated the importance of testing infrastructure configuration alongside business logic.

Reflection was used to inspect the HTTP request factory timeout values. Although this enables precise verification, the tests depend on the internal implementation of the Spring library.

The complete mutation coverage was achieved without introducing additional production-code changes or manually excluding surviving mutants.

### Evidence

- AwsClientsConfigTest.java
- TariffClientConfigTest.java
- ClockConfigTest.java
- ManifestKeysTest.java
- evidence/LO4/batch-C-configuration/