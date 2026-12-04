# Code Instrumentation

## Objective

Instrumentation was introduced to improve the observability of the shipment registration process, particularly its internal processing stages, external dependency interactions and failure recovery.

## Existing Instrumentation

The original implementation already provided several mechanisms supporting testability:

- Injectable Clock for deterministic registration timestamps.
- SLF4J logging for registration and failure events.
- Mockito argument capture and interaction verification.
- Spring Boot Actuator for application health monitoring.

JaCoCo was additionally introduced to measure structural coverage.

## Additional Instrumentation

ShipmentRegistrationService.java was extended with the following diagnostic events:

| Event | Information recorded |
|---|---|
| REGISTRATION_STARTED | Manifest identifier |
| DUPLICATE_REJECTED | Rejected manifest identifier |
| ARCHIVE_COMPLETED | Shipment reference, byte count and duration |
| PRICING_COMPLETED | Rated parcel count, unrated parcel count and duration |
| INDEX_COMPLETED | Database write duration |
| CLEANUP_STARTED | Beginning of failure recovery |
| CLEANUP_COMPLETED | Successful return from archive removal |
| REGISTRATION_COMPLETED | Overall registration duration |

System.nanoTime() was used to measure elapsed time because it provides a monotonic time source suitable for duration measurements.

Diagnostic logging was configured through logback-test.xml, allowing detailed observation during testing without permanently enabling DEBUG logging in production.

## Verification Results

Following instrumentation, the original regression test suite was executed on 3 December 2026.

All 14 tests passed, with no failures, errors or skipped tests.

The diagnostic output demonstrated four relevant scenarios:

1. Successful registration, including archiving, pricing and indexing.
2. Duplicate rejection before archive creation.
3. Simulated DynamoDB failure followed by archive cleanup.
4. Successful registration containing one rated and one unrated parcel.

One observed successful registration recorded the following measurements:

| Stage | Duration (ms) |
|---|---:|
| Archive | 0.0374 |
| Pricing | 0.4358 |
| Indexing | 0.0222 |
| Overall registration | 6.5312 |

These measurements demonstrate the operation of the instrumentation. They do not represent production performance because the tests used mocked or in-memory dependencies.

## Supporting Evidence

- src/main/java/de/campusshop/dispatch/service/ShipmentRegistrationService.java
- src/test/resources/logback-test.xml
- evidence/instrumentation/regression-test-output.txt
- evidence/instrumentation/surefire-reports/