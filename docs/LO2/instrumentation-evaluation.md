# Evaluation of Code Instrumentation

## Effectiveness

The additional instrumentation improved the visibility of internal registration behaviour without introducing regressions detectable by the original test suite.

The recorded events allow individual processing stages to be distinguished and correlated using shipment identifiers. This is particularly useful when investigating failures involving multiple external dependencies.

The simulated DynamoDB failure demonstrated the usefulness of the instrumentation. The diagnostic output recorded successful archiving and pricing, followed by a database exception and the subsequent cleanup operation.

Similarly, the duplicate registration scenario demonstrated that rejection occurred before subsequent processing stages were reached.

## Strengths

| Mechanism | Benefit |
|---|---|
| Stage timings | Identifies potential processing bottlenecks |
| Shipment identifiers | Correlates events within a registration |
| Rated and unrated counters | Provides visibility of partial pricing failures |
| Cleanup events | Observes failure-recovery behaviour |
| Injectable Clock | Supports deterministic tests |
| JaCoCo | Identifies unexecuted code |
| Mockito | Verifies dependency interactions |

## Limitations

Diagnostic logging introduces additional computational overhead, potentially affecting performance measurements. DEBUG logging should therefore be disabled during external performance benchmarks unless its overhead is specifically being investigated.

The successful completion of a mocked archive removal operation does not prove that an actual S3 object has been deleted. Integration tests must independently inspect persistent storage.

The instrumentation records the duration of successful processing stages but does not comprehensively measure the duration of failed external operations.

Furthermore, although shipment identifiers allow events to be correlated within the application, the implementation does not provide complete distributed tracing across external services.

The existing regression tests establish that no detectable regressions were introduced. They do not establish that the instrumentation is correct for every possible execution path.

Adding instrumentation also changes the amount of executable code. Consequently, comparisons with baseline coverage and mutation measurements must account for changes in the implementation.

## Potential Improvements

Future improvements could include:

- Micrometer metrics for registration duration, failure counts and cleanup outcomes.
- Distributed tracing across the tariff service and storage operations.
- Recording durations for unsuccessful external calls.
- Automated assertions over captured diagnostic events.
- Independent verification of persistent storage following failure recovery.
- Measurement of instrumentation overhead.

## Overall Assessment

The instrumentation provides useful visibility into the registration lifecycle and supports investigation of functional and recovery requirements.

However, diagnostic output must be supplemented with explicit assertions and integration tests. Instrumentation provides observations of behaviour rather than independent proof of correctness.

### Automated Instrumentation Verification

During Batch 5, three automated diagnostic tests were introduced using OutputCaptureExtension. These verified successful registration event ordering, duplicate rejection without subsequent processing events, and cleanup events following an injected database failure.

All three diagnostic tests passed as part of the complete 101-test regression suite. This improved the repeatability of instrumentation verification and addressed the earlier limitation of relying on manual log inspection.

However, the assertions remain dependent on diagnostic event names and logging configuration.