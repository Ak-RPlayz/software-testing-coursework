# LO5.2: Continuous Integration Pipeline

## Pipeline Construction

GitHub Actions was selected to automate regression testing and quality assessment whenever changes are pushed to the repository.

The workflow is defined in .github/workflows/ci.yml and executes using an Ubuntu runner with Java 21 and Maven.

## Automated Quality Gates

| Metric | Minimum threshold |
|---|---:|
| Instruction coverage | 90% |
| Branch coverage | 95% |
| Line coverage | 90% |
| Method coverage | 90% |
| Mutation coverage | 85% |
| Mutation test strength | 95% |

Python scripts automatically evaluate the JaCoCo and PIT XML reports against these thresholds.

The pipeline fails if regression tests fail or any quality threshold is not satisfied.

Testing reports are uploaded as downloadable artifacts, including when earlier pipeline stages fail.

## Successful Pipeline Verification

The initial pipeline completed successfully.

All regression tests, structural coverage checks and mutation testing quality gates passed.

Regression testing required 44 seconds, while mutation testing required two minutes and 32 seconds.

The successful execution demonstrates that the automated Java test suite can operate independently of the original Windows development environment.

## Limitations

The pipeline currently automates the Java test suite, structural coverage analysis and mutation testing.

Docker-based system testing, performance experiments and concurrent registration experiments remain separate manual executions.

## Evidence

- .github/workflows/ci.yml
- evidence/LO5/successful-pipeline/