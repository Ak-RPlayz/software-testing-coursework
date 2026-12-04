# Baseline Testing Results

## Objective

Establish the effectiveness and coverage of the existing ILP Coursework 2 test suite before introducing additional testing techniques.

## Testing Environment

- Java 21
- Maven
- JUnit 5
- JaCoCo 0.8.13
- Original CampusShop Dispatch implementation

## Test Execution

Command: `.\mvnw.cmd clean test`

| Metric | Result |
|---|---:|
| Tests executed | 14 |
| Tests passed | 14 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |

## Code Coverage

| Criterion | Covered | Total | Percentage |
|---|---:|---:|---:|
| Instructions | 1134 | 1774 | 63.9% |
| Branches | 26 | 34 | 76.5% |
| Lines | 218 | 378 | 57.7% |
| Methods | 74 | 104 | 71.2% |
| Classes | 33 | 40 | 82.5% |

## Initial Evaluation

Although all 14 existing tests passed, significant portions of the implementation remain untested. The repository package has only 19% instruction coverage and 0% branch coverage. This is particularly important because the repository layer manages persistent storage and data integrity.

The service package achieves 94% instruction coverage and 100% branch coverage. However, structural coverage alone does not guarantee fault detection effectiveness.

Further testing will focus on repository behaviour, external dependency failures, boundary values, API validation and mutation testing.

## Supporting Evidence

- `surefire-reports/`
- `jacoco/index.html`
- `coverage-summary.png`