# Evaluation of the Testing Strategy

## Appropriateness of Selected Techniques

The testing strategy combines specification-based, structural, statistical and fault-based testing because no individual technique provides sufficient assurance of software quality.

| Technique | Strength | Limitation |
|---|---|---|
| Equivalence partitioning | Reduces redundant input testing. | Assumes values within a partition behave similarly. |
| Boundary value analysis | Identifies errors around validation and rounding thresholds. | May overlook faults unrelated to boundaries. |
| Pairwise testing | Reduces combinatorial test costs. | Does not guarantee coverage of higher-order interactions. |
| Decision tables | Systematically examine business rules. | Large numbers of conditions can make tables complex. |
| State-transition testing | Examines lifecycle behaviour and event sequences. | Abstract models may omit relevant implementation details. |
| Structural coverage | Identifies unexecuted code. | Execution does not guarantee detection of incorrect behaviour. |
| Mutation testing | Evaluates test assertions and fault detection effectiveness. | Artificial mutations may not represent real faults. Equivalent mutants complicate interpretation. |
| Fault injection | Evaluates resilience and failure recovery. | Simulated failures may differ from production failures. |
| Property-based testing | Explores a wider range of generated inputs. | Incorrect or incomplete properties may fail to expose faults. |
| Performance testing | Provides quantitative efficiency measurements. | Results depend on workload and hardware configuration. |
| Static analysis | Identifies potential defects without execution. | May produce false positives and overlook runtime issues. |

## Use of Test Doubles

Mocks allow controlled and repeatable testing of external dependency failures. They also enable verification of interactions such as ensuring that invalid registrations do not write to persistent storage.

However, mocks may not accurately reproduce actual AWS SDK behaviour or external service responses. Consequently, mocked integration tests will be supplemented by tests against LocalStack and the reference tariff service.

LocalStack itself is an emulator and cannot provide complete assurance that the application behaves identically on production AWS infrastructure.

## Test Oracle Limitations

Many functional requirements have deterministic expected results. These include pricing calculations, HTTP status codes and archived manifest bytes.

Performance and reliability are more difficult to evaluate because the original specification does not provide a representative operational profile or explicit service-level targets.

Supplementary targets will therefore be justified and evaluated within the limitations of the controlled testing environment.

## Baseline-Driven Strategy

The original test suite passed all 14 tests but achieved only 63.9% instruction coverage and 65.06% mutation coverage.

Approximately 82.76% of mutants not killed were associated with a lack of coverage. This motivates extending the range of exercised functionality rather than exclusively strengthening existing assertions.

High service-layer branch coverage does not establish correctness. Mutation testing and property-based testing will additionally assess the effectiveness of tests within this layer.

## Overall Assessment

The combination of testing techniques is appropriate because it examines the application from complementary perspectives.

Unit tests provide fast and isolated feedback. Integration tests examine dependencies and failure handling. System tests assess complete operational workflows. Structural and mutation testing provide measurable indicators of testing adequacy.

Nevertheless, successful testing cannot demonstrate the absence of faults. Confidence in the system will depend on the representativeness of test inputs, the accuracy of test oracles and the limitations of the testing environment.