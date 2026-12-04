# LO5.3: Automated Testing

## Automated Test Suite

The automated Java test suite contains unit tests, integration tests, parameterised tests and property-based tests.

GitHub Actions executes the test suite automatically following repository changes.

JaCoCo measures structural coverage, while PIT evaluates fault detection through mutation testing.

## Automated Quality Assessment

The pipeline evaluates XML reports against predefined numerical thresholds.

This ensures that changes are assessed against both functional correctness and test adequacy requirements.

A successful build alone is insufficient because passing tests may still provide inadequate coverage or weak assertions.

## Evidence Preservation

The workflow uploads Surefire, JaCoCo and PIT reports as downloadable artifacts.

Evidence uploading is configured to execute even if an earlier pipeline stage fails, supporting failure diagnosis and reproducibility.

## Limitations

The automated pipeline does not currently execute the external Docker-based system tests or performance experiments.

These experiments require additional infrastructure and environmental controls.

The timing instrumentation tests may also be influenced by scheduling variation on shared CI runners.

## Supporting Evidence

- .github/workflows/ci.yml
- src/test/java/
- evidence/LO5/successful-pipeline/
- evidence/LO5/failed-pipeline/