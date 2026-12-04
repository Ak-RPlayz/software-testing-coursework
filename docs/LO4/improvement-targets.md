# LO4.2: Test Improvement Targets

## Quantitative Targets

| Metric | Initial measurement | Target |
|---|---:|---:|
| Instruction coverage | 91.95% | Maintain at least 90% |
| Branch coverage | 97.37% | Maintain at least 95% |
| Line coverage | 92.81% | Maintain at least 90% |
| Method coverage | 88.57% | At least 90% |
| Mutation coverage | 76.04% | At least 85% |
| Mutation test strength | 85.88% | At least 95% |

## Qualitative Targets

Improve diagnostic assertion effectiveness, verify persistent deletion interactions, exercise omitted exception paths and validate configuration behaviour.

Maintain all existing functional and system test behaviour following the improvements.

Avoid artificial exclusion of undetected mutants solely to increase reported mutation scores.

## Evaluation Method

JaCoCo and PIT measurements will be repeated following each improvement batch.

Changes in coverage, killed mutants, surviving mutants and uncovered mutants will be compared against the LO3 measurements.

Where surviving mutants remain, their relevance and testability will be evaluated individually.