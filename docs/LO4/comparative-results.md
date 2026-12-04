# LO4.3: Comparative Test Suite Evaluation

## Structural Coverage Comparison

| Metric | Baseline | LO3 Final | LO4 Final |
|---|---:|---:|---:|
| Instructions | 63.92% | 91.95% | 99.27% |
| Branches | 76.47% | 97.37% | 97.37% |
| Lines | 57.67% | 92.81% | 99.04% |
| Methods | 71.15% | 88.57% | 99.05% |
| Classes | 82.50% | 92.50% | 100% |

## Mutation Testing Comparison

| Metric | Baseline | LO3 | Batch A | Batch B | Batch C |
|---|---:|---:|---:|---:|---:|
| Generated | 83 | 96 | 96 | 96 | 96 |
| Killed | 54 | 73 | 81 | 88 | 96 |
| Survived | 5 | 12 | 4 | 1 | 0 |
| Uncovered | 24 | 11 | 11 | 7 | 0 |
| Mutation coverage | 65.06% | 76.04% | 84.38% | 91.67% | 100% |
| Test strength | 91.53% | 85.88% | 95.29% | 98.88% | 100% |

## Comparative Analysis

The original test suite achieved moderate structural coverage but left 24 generated mutants uncovered.

The LO3 testing activities substantially improved structural and mutation coverage. However, mutation test strength initially decreased, indicating that newly exercised functionality was not always accompanied by sufficiently strong assertions.

LO4 addressed this limitation through mutation-guided test improvements.

Batch A strengthened instrumentation assertions, killing eight additional mutants through a single test.

Batch B improved service and exception handling verification, killing seven additional mutants.

Batch C addressed configuration and repository utility weaknesses, killing the remaining eight mutants.

The total number of mutants remained constant throughout LO4, enabling direct comparisons between improvement batches.

## Target Evaluation

All predefined overall structural coverage and mutation testing targets were achieved.

Mutation coverage exceeded its target by 15 percentage points, while test strength exceeded its target by five percentage points.

## Evidence

- evidence/baseline/
- evidence/LO3/batch-09-final/
- evidence/LO4/batch-A-instrumentation/
- evidence/LO4/batch-B-service/
- evidence/LO4/batch-C-configuration/