# LO5.4: Continuous Integration Evaluation

## Successful Execution

The GitHub Actions pipeline successfully executed the Java regression suite, structural coverage analysis and mutation testing.

All configured quality gates passed, and testing reports were uploaded successfully.

Regression testing required 44 seconds, while mutation testing required 152 seconds.

Execution on an Ubuntu runner demonstrated that the Java test suite was portable beyond the original Windows development environment.

## Failure Detection Experiment

A separate demonstration branch was created to introduce an intentionally failing assertion without affecting the main implementation.

The expected outcome is that Maven rejects the failing test, subsequent quality assessment stages are skipped, and available failure evidence is retained.

The actual outcome is recorded in the accompanying workflow evidence.

## Evaluation

Continuous integration reduces reliance on manually executing tests after implementation changes.

The introduction of quantitative quality gates provides additional protection against reductions in test coverage and fault detection effectiveness.

However, mutation testing represents a substantial proportion of the pipeline execution time. Larger applications may benefit from running comprehensive mutation analysis less frequently while retaining regression testing on every commit.

## Further Improvements

Future improvements could include automated Docker-based system testing, static analysis, dependency vulnerability checks and mandatory review before merging changes.

Branch protection could enforce successful quality checks before modifications are accepted into the main branch.

## Supporting Evidence

- .github/workflows/ci.yml
- evidence/LO5/successful-pipeline/
- evidence/LO5/failed-pipeline/