# LO4.1: Test Suite Gap Analysis

## Initial Evaluation

Following the completion of LO3, the test suite achieved 91.95% instruction coverage, 97.37% branch coverage and 92.81% line coverage.

However, mutation coverage was 76.04%, while mutation test strength was 85.88%. These measurements fell below the predefined targets of 85% and 95% respectively.

Of the 96 generated mutants, 73 were killed, 12 survived and 11 had no coverage.

## Classification of Undetected Mutants

| Area | Survived | Uncovered |
|---|---:|---:|
| Timing instrumentation | 8 | 0 |
| Shipment query service | 1 | 2 |
| Manifest reader | 1 | 0 |
| Configuration | 1 | 6 |
| Exception handling | 1 | 2 |
| Repository utilities | 0 | 1 |
| Total | 12 | 11 |

## Identified Weaknesses

Eight surviving mutants were associated with elapsed-time arithmetic introduced during the instrumentation improvements in LO2.

Although existing tests verified diagnostic event presence and ordering, they did not validate the numerical timing values.

Other surviving mutants indicated insufficient assertions relating to archive deletion, validation messages, exception attributes and clock configuration.

Uncovered mutants identified previously untested error handling paths, configuration methods and repository utilities.

## Improvement Strategy

Targeted improvements are divided into three batches:

1. Strengthen numerical assertions for diagnostic instrumentation.
2. Extend service and exception handling tests.
3. Extend configuration and repository utility tests.

The same mutation testing configuration will be used after each batch to evaluate the improvements.

## Evidence

- evidence/LO3/batch-09-final/jacoco/
- evidence/LO3/batch-09-final/pit-reports/
- evidence/LO4/undetected-mutants.csv