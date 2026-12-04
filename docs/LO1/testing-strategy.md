# Testing Strategy

## 1. Risk-Based Prioritisation

Testing effort will be allocated according to the consequences of failure and weaknesses identified in the baseline test suite.

| Area | Risk | Priority |
|---|---|---|
| Storage consistency | Lost or orphaned shipment evidence | Critical |
| Charge calculation | Incorrect financial charges | High |
| Duplicate detection | Multiple registrations of the same manifest | High |
| External tariff failures | Registration failures or incorrect charges | High |
| Input validation | Invalid data entering persistent storage | High |
| Shipment retrieval | Incorrect or missing operational information | High |
| Configuration | Deployment failures | Medium |
| Maintainability | Increased likelihood of future defects | Medium |

The baseline JaCoCo results identified repository instruction coverage of 19% and branch coverage of 0%. PIT additionally identified 24 mutants without coverage. Therefore, repository behaviour and previously uncovered failure paths will receive particular attention.

## 2. Specification-Based Testing

Expected outputs will be derived independently from the ILP specification rather than copied from the implementation.

Pricing tests will compare calculated charges against independently determined expected results. API tests will verify response codes, response structures and persistent side effects.

## 3. Equivalence Partitioning

Inputs will be divided into classes expected to exhibit similar behaviour.

Examples include valid and invalid UUIDs, known and unknown tariff codes, valid and invalid dates, and positive and non-positive parcel weights.

Representative values from each partition will be tested.

## 4. Boundary Value Analysis

Boundary tests will examine the transition between accepted and rejected parcel weights and values close to monetary rounding thresholds.

The weight validation tests will include zero, negative values and small positive values.

Pricing tests will examine values immediately below, at and above half-cent rounding boundaries.

## 5. Category Partition and Pairwise Testing

Manifest inputs will be divided into categories such as identifier validity, date validity, parcel count, weight and tariff availability.

Error choices will be tested independently where appropriate. Pairwise combinations will be used for compatible categories to reduce the number of test cases while retaining coverage of two-way interactions.

## 6. Decision Table Testing

Decision tables will be used to examine registration behaviour under different conditions, including manifest validity, duplicate status, tariff availability and persistence failures.

Expected actions will include HTTP responses, archive writes, database writes, parcel rating and cleanup operations.

## 7. State-Transition Testing

A shipment lifecycle model will represent an unregistered shipment, a registered shipment and a deleted shipment.

Tests will exercise registration, retrieval, duplicate registration and deletion. Invalid operations and relevant sequences will also be examined.

## 8. Structural Testing

JaCoCo will measure instruction, branch, line and method coverage.

Coverage results will guide the selection of additional tests, particularly for previously unexecuted repository methods and error-handling paths.

## 9. Mutation Testing

PIT will introduce controlled mutations into the Java implementation. Mutation coverage and test strength will be compared against baseline measurements.

Surviving mutants will be investigated to identify weak assertions, uncovered code and possible equivalent mutants.

## 10. Fault Injection

External dependency failures will be deliberately simulated using mocks, controlled HTTP responses and dedicated test environments.

Scenarios will include unknown tariffs, timeouts, HTTP server errors, database write failures and archive failures.

Tests will examine graceful degradation, cleanup behaviour and error reporting.

## 11. Property-Based Testing

Generated inputs will be used to evaluate general properties rather than relying exclusively on manually selected examples.

Potential properties include:

- Charge calculations are non-negative for non-negative tariff components and positive weights.
- Increasing parcel weight cannot decrease the charge when the price per kilogram and surcharge are non-negative.
- Total shipment charge equals the sum of rounded rated parcel charges.
- Parcel count equals the number of submitted parcels.

Generated failures will be recorded with their input values and random seeds where supported.

## 12. Performance and Concurrency Testing

Repeated requests will be used to measure response times and throughput under different workload levels.

Concurrent requests using identical manifest numbers will test whether duplicate detection remains effective when requests overlap.

Storage side effects will be inspected to detect inconsistencies that may not be visible from HTTP responses alone.

## 13. Static Analysis and Reviews

Structured inspections will examine architectural boundaries, exception handling, resource management, concurrency and maintainability.

Automated static analysis will supplement, rather than replace, manual inspection.