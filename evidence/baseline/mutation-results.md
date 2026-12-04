# Baseline Mutation Testing

## Objective

Evaluate the fault detection effectiveness of the original test suite using mutation testing.

## Configuration

- PIT version: 1.18.2
- JUnit 5 plugin: 1.2.2
- Original test suite: 14 tests
- Target package: de.campusshop.dispatch

## Results

| Metric | Result |
|---|---:|
| Classes analysed | 20 |
| Generated mutants | 83 |
| Killed mutants | 54 |
| Covered mutants | 59 |
| Mutants without coverage | 24 |
| Covered mutants not killed | 5 |
| Mutation coverage | 65.06% |
| Test strength | 91.53% |
| PIT line coverage | 194/353 (54.96%) |

## Evaluation

The original test suite killed 54 of the 83 generated mutants. Although mutation coverage was approximately 65%, test strength was considerably higher at 91.53%.

Of the 29 mutants that were not killed, 24 had no coverage, accounting for approximately 82.76% of all undetected mutants. This suggests that insufficient code coverage is the primary weakness of the baseline test suite.

The repository package achieved 56% mutation coverage but 100% test strength. This indicates that additional tests targeting previously uncovered repository functionality could improve mutation coverage.

Covered mutants that were not killed require further investigation to identify weaknesses in test assertions or possible equivalent mutants.

## Limitations

Artificial mutations may not accurately represent all real software faults. Equivalent mutants have not yet been identified or excluded. PIT and JaCoCo also analyse different sets of executable code, so their line coverage measurements should not be directly compared.

## Supporting Evidence

- pit-reports/index.html
- pit-reports/mutations.xml
- mutation-summary.png