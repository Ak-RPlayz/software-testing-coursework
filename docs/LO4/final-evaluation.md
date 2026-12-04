# LO4.4: Final Evaluation of Test Effectiveness

## Effectiveness of Improvements

The final test suite achieved 99.27% instruction coverage, 97.37% branch coverage, 99.04% line coverage and 100% mutation coverage.

Mutation-guided improvements were particularly effective because they identified specific weaknesses rather than encouraging indiscriminate test expansion.

The instrumentation experiment demonstrated that high structural coverage can coexist with insufficient assertions. Strengthening a single test killed eight previously surviving mutants.

## Comparison of Testing Techniques

Structural testing identified unexecuted implementation paths but could not independently determine whether assertions were effective.

Mutation testing identified weaknesses in both execution coverage and assertion quality.

Property-based testing extended numerical input coverage through 2,500 generated checks, while pairwise testing reduced the number of representative input combinations required.

System testing verified interactions between the application, tariff service, S3 and DynamoDB.

Concurrency testing exposed a duplicate registration race condition that was not detected by conventional sequential tests or structural coverage measurements.

## Defect Detection and Correction

Five application defect instances were identified during the testing process.

Four were corrected through validation and tariff handling modifications. The concurrent duplicate registration defect was mitigated within the tested single-instance deployment.

Following this mitigation, incorrect duplicate acceptances decreased from 39 to zero across five repeated concurrency experiments.

All 270 valid performance requests continued to succeed, and the predefined performance targets remained satisfied.

## Remaining Limitations

A mutation score of 100% does not establish that the application is defect-free. It demonstrates that all mutants generated under the selected mutation operators and configuration were detected.

Structural coverage remains below 100%, with one uncovered branch and four uncovered lines.

External system tests are not included in the Java coverage measurements.

Performance experiments were conducted using LocalStack and a local Docker environment. Their results cannot be directly generalised to production AWS deployments.

The concurrency mitigation does not guarantee distributed uniqueness across multiple application instances.

Timing assertions remain dependent on real execution time, while configuration tests using reflection depend on library implementation details.

## Further Improvements

A production deployment would benefit from database-backed atomic manifest uniqueness, distributed concurrency testing, extended fault injection and longer-duration workload experiments.

An injectable monotonic clock could improve the determinism of timing instrumentation tests.

## Overall Evaluation

The combination of specification-based testing, structural analysis, mutation testing, property-based testing and system-level experiments provided stronger evidence than any individual technique.

The final suite satisfies the established quantitative coverage targets while retaining explicit recognition of the limitations of those measurements.