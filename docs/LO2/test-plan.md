# Test Plan

## 1. Purpose

The purpose of this test plan is to evaluate the correctness, robustness, performance and maintainability of the CampusShop DataHub Dispatch Manifest Hub.

The plan is derived from the requirements and testing strategies identified in LO1 and will be refined throughout the testing process.

## 2. Baseline

The original ILP implementation was evaluated before introducing additional tests.

| Metric | Baseline |
|---|---:|
| Tests executed | 14 |
| Tests passed | 14 |
| Instruction coverage | 63.9% |
| Branch coverage | 76.5% |
| Line coverage | 57.7% |
| Method coverage | 71.2% |
| Mutation coverage | 65.06% |
| Test strength | 91.53% |

The repository package achieved only 19% instruction coverage and 0% branch coverage. Furthermore, 24 of the 83 generated mutants were not covered by any test.

These findings motivate additional testing of persistent storage, external dependencies and previously uncovered execution paths.

## 3. Testing Objectives

- Verify compliance with the original ILP functional requirements.
- Evaluate the handling of invalid inputs and external dependency failures.
- Verify consistency between S3 and DynamoDB.
- Improve structural coverage and mutation coverage.
- Evaluate performance and concurrent behaviour.
- Establish a repeatable automated testing process.

## 4. Test Environment

| Component | Technology |
|---|---|
| Application | Java 21 and Spring Boot |
| Build system | Maven |
| Unit testing | JUnit 5 |
| Test doubles | Mockito |
| HTTP testing | MockMvc and HTTP clients |
| Storage integration | LocalStack and AWS SDK |
| External dependency simulation | Controlled tariff responses |
| Structural coverage | JaCoCo |
| Mutation testing | PIT |
| Deployment | Docker Compose |
| Automation | GitLab CI |

## 5. Planned Testing Activities

| Test group | Requirements | Testing activities | Priority |
|---|---|---|---|
| TP01 | R01, R02 | Pricing calculations and rounding boundaries | High |
| TP02 | R03, R04, R17 | Invalid JSON, invalid fields and error responses | High |
| TP03 | R07–R10 | Rated and unrated parcel combinations | High |
| TP04 | R05, Q04 | Sequential and concurrent duplicate detection | High |
| TP05 | R06, R11, R15 | Archive integrity and storage consistency | Critical |
| TP06 | R08 | Tariff service errors and timeouts | High |
| TP07 | R12, Q05 | Persistence failure and cleanup | Critical |
| TP08 | R13, R14, R16 | Retrieval, ordering and shipment lifecycle | High |
| TP09 | R18 | Database query and index verification | High |
| TP10 | R19, R21 | Configuration and application health | Medium |
| TP11 | Q01–Q03 | Performance, throughput and request success rate | Medium |
| TP12 | R20, Q06 | Code inspection and static analysis | Medium |
| TP13 | All applicable requirements | Structural and mutation testing | High |
| TP14 | All applicable automated tests | Continuous integration and regression testing | High |

## 6. Testing Sequence

### Phase 1: Baseline

Execute the original test suite and collect JaCoCo and PIT reports before modifying the implementation.

### Phase 2: Unit Testing

Extend tests for pricing, mapping, business logic and repository interactions. Apply boundary value analysis, equivalence partitioning and property-based testing.

### Phase 3: Integration Testing

Test interactions with S3, DynamoDB and the external tariff service. Inject controlled failures and verify cleanup operations.

### Phase 4: System Testing

Exercise complete shipment workflows using the public HTTP API. Verify both response contents and persistent storage side effects.

### Phase 5: Quality Attribute Testing

Conduct repeated performance measurements and concurrent request testing. Record workload parameters, response times, throughput and failures.

### Phase 6: Evaluation

Recalculate structural coverage and mutation coverage. Investigate surviving mutants, assess unmet testing targets and identify limitations.

### Phase 7: Automation

Implement a continuous integration pipeline that automatically executes appropriate tests and preserves testing reports.

## 7. Proposed Adequacy Targets

| Criterion | Target |
|---|---:|
| Instruction coverage | At least 90% |
| Branch coverage | At least 95% |
| Line coverage | At least 90% |
| Method coverage | At least 90% |
| Repository instruction coverage | At least 90% |
| Mutation coverage | At least 85% |
| Test strength | At least 95% |
| Specified functional test pass rate | 100% |

These targets are supplementary testing objectives rather than requirements from the original ILP specification. Performance targets will be established before the corresponding workload experiments.

Failure to achieve a target will be investigated and justified rather than concealed by excluding difficult tests or code.

## 8. Entry and Exit Criteria

Testing may begin once the application builds successfully and the required test environment is available.

Testing will be considered complete for the coursework when:

- Planned test groups have been executed or omissions justified.
- Test results have been recorded.
- Discovered defects have been documented.
- Coverage and mutation measurements have been collected.
- Unmet targets have been investigated.
- Remaining risks have been evaluated.

## 9. Defect Reporting

Each discovered defect will be recorded using a unique identifier, associated requirement, reproduction steps, expected behaviour, observed behaviour, severity and resolution status.

Where a defect is corrected, a regression test will be retained.

## 10. Plan Evolution

| Revision | Change | Motivation |
|---|---|---|
| V1.0 | Established baseline tests and measurements | Evaluate the original implementation |
| V1.1 | Prioritised repository testing | Low structural and mutation coverage |
| V1.2 | Added investigation of surviving mutants | Identify weaknesses in fault detection |
| V1.3 | Established coverage and mutation targets | Provide measurable evaluation criteria |

Further revisions will be documented as testing progresses.