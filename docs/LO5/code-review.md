# LO5.1: Structured Code Review

## Review Objective

The review evaluates the correctness, reliability, maintainability, testability and configuration of the Dispatch Manifest Hub implementation.

## Review Scope

- ShipmentRegistrationService
- ShipmentQueryService
- ManifestReader
- DispatchManifest and CarrierDto
- SimulationTariffClient
- DynamoShipmentRepository
- S3ManifestArchive
- ProblemReportAdvice
- AWS and tariff client configuration

## Review Checklist

| Review criterion | Assessment |
|---|---|
| Input validation | Null and malformed inputs require explicit handling |
| Identifier validation | Manifest and carrier identifiers require UUID validation |
| Numerical correctness | Monetary arithmetic must preserve rounding requirements |
| Exception handling | Dependency failures require appropriate recovery |
| Concurrency | Duplicate checks and writes require atomicity |
| Data integrity | Archived manifests must preserve original bytes |
| Resource management | External clients must be correctly configured |
| Observability | Diagnostic measurements require numerical verification |
| Testability | Dependencies should permit isolation through mocking |
| Error disclosure | Internal exception information should not reach consumers |

## Findings

### CR-001: Non-Atomic Duplicate Registration

Severity: High

The manifest existence check and subsequent registration are separate operations, allowing overlapping requests to register duplicate manifests.

An in-memory reservation mechanism was introduced and verified through repeated concurrency experiments.

A database-backed atomic reservation is recommended for distributed deployments.

Related defect: DEF-005.

### CR-002: Incomplete Input Validation

Severity: High

Identifier validation and null manifest handling were insufficient in the original implementation.

Explicit validation was introduced and verified through negative and boundary tests.

Related defects: DEF-001, DEF-002 and DEF-003.

### CR-003: Unhandled Numeric Overflow

Severity: High

Simulation tariff identifiers containing excessively large numerical values could trigger NumberFormatException.

Explicit exception handling was introduced.

Related defect: DEF-004.

### CR-004: Insufficient Diagnostic Assertions

Severity: Medium

The initial instrumentation tests verified diagnostic event presence without validating elapsed-time arithmetic.

Controlled delays and numerical assertions were introduced, killing eight previously surviving mutants.

### CR-005: Untested Configuration Behaviour

Severity: Medium

The in-memory integration profile did not sufficiently exercise AWS client and tariff request configuration.

Dedicated configuration tests were introduced, verifying client creation, credentials, region and timeout settings.



