# Defect Register

## 1. Purpose

This register records confirmed software defects discovered during the testing process. Each defect is associated with a requirement, detection technique, expected behaviour, actual behaviour, severity and resolution status.

The register also supports the evaluation of fault detection yield and regression testing effectiveness.

## 2. Defect Summary

| Defect ID | Requirement | Description | Severity | Status |
|---|---|---|---|---|
| DEF-001 | R04, R17 | Null manifest produces HTTP 500 instead of HTTP 400 | Medium | Resolved |
| DEF-002 | R04 | Invalid carrier UUID accepted | High | Resolved |
| DEF-003 | R04 | Invalid manifest UUID accepted | High | Resolved |

## 3. Detailed Defect Records

### DEF-001: Null Manifest Handling

- **Component:** ManifestReader.java
- **Detection technique:** Equivalence partitioning
- **Test method:** rejectsNullManifest()
- **Input:** JSON literal null
- **Expected behaviour:** HTTP 400 Bad Request.
- **Actual behaviour:** HTTP 500 Internal Server Error.
- **Root cause:** Jackson deserialises the JSON literal null into a Java null reference. The application attempts to validate this reference, resulting in an IllegalArgumentException.
- **Severity:** Medium
- **Corrective action:** Added an explicit null check before Jakarta validation. A ManifestValidationException is now thrown when the deserialised manifest is null.
- **Regression result:** Passed.
- **Status:** Resolved.

### DEF-002: Invalid Carrier UUID Accepted

- **Component:** CarrierDto.java
- **Detection technique:** Category partitioning and specification-based testing
- **Test method:** rejectsInvalidCarrierUuid()
- **Input:** carrierId = "not-a-uuid"
- **Expected behaviour:** HTTP 400 with error code VALIDATION_FAILED.
- **Actual behaviour:** HTTP 201 Created. The invalid identifier was accepted and a shipment was registered in the in-memory persistence environment.
- **Root cause:** The carrierId field used a NotBlank constraint but did not enforce the required UUID format.
- **Severity:** High
- **Corrective action:** Added a Pattern constraint enforcing the canonical UUID structure.
- **Regression result:** Passed.
- **Status:** Resolved.

### DEF-003: Invalid Manifest UUID Accepted

- **Component:** DispatchManifest.java
- **Detection technique:** Category partitioning and specification-based testing
- **Test method:** rejectsInvalidManifestUuid()
- **Input:** manifestNo = "not-a-uuid"
- **Expected behaviour:** HTTP 400 with error code VALIDATION_FAILED.
- **Actual behaviour:** HTTP 201 Created. A shipment was successfully

### DEF-004: Unhandled Numerical Overflow in Tariff Code Parsing

- **Component:** SimulationTariffClient.java
- **Detection technique:** Boundary value analysis and robustness testing
- **Test method:** returnsEmptyForInvalidTariffCodes()
- **Inputs:** TRF-2147483648 and TRF-999999999999999999999
- **Expected behaviour:** Return Optional.empty() for unknown tariff codes.
- **Actual behaviour:** NumberFormatException thrown during integer parsing.
- **Root cause:** Integer.parseInt() is executed before the catalogue range is checked, without handling values exceeding the Java integer range.
- **Severity:** High, because an unexpected tariff code could interrupt shipment registration when simulation mode is enabled.
- **Corrective action:** Introduce exception handling around integer parsing and return Optional.empty() when conversion fails.
- **Regression result:** Pending.
- **Status:** Open.

Both unsuccessful test cases originate from the same underlying defect and are therefore counted as one confirmed defect instance.

### Test Fixture Issue: TF-001

- **Component:** RestTariffClientTest.java
- **Test method:** correctlyMapsSuccessfulTariffResponse()
- **Cause:** The mocked JSON response used the field name code instead of tariffCode.
- **Corrective action:** Align the simulated response with the expected TariffResponse structure.
- **Classification:** Test fixture defect, not an application defect.

This issue is excluded from the application fault detection yield.

## DEF-005: Concurrent Duplicate Manifest Registration

**Severity:** High

**Status:** Open – mitigation implemented, regression verification pending

**Affected requirements:** R05, Q04

**Detection technique:** Synchronised concurrent system testing.

### Description

Multiple concurrent requests containing the same manifest number were successfully registered despite the requirement to reject duplicate manifests.

### Expected Behaviour

For each experiment containing ten concurrent requests sharing one previously unused manifest number, exactly one request should return HTTP 201 and the remaining nine should return HTTP 409.

### Actual Behaviour

All five concurrent duplicate registration experiments failed.

Of the 50 submitted requests, 44 returned HTTP 201 and six returned HTTP 409.

Consequently, 39 of the 45 requests expected to be rejected were incorrectly accepted.

### Root Cause

The duplicate existence check and subsequent DynamoDB write are separate, non-atomic operations.

Multiple requests can pass the existence check before any request completes registration. The DynamoDB global secondary index does not independently enforce manifest number uniqueness.

### Impact

Duplicate shipment records and unnecessary archived manifests may be created. This could lead to incorrect shipment processing, duplicated charges and inconsistent business records.

### Corrective Action

An atomic in-memory reservation of manifest numbers is introduced using a concurrent set.

The reservation prevents overlapping registrations of the same manifest within a single application instance. Reservations are released using a finally block to permit subsequent attempts following unsuccessful registration.

### Remaining Limitations

The mitigation does not guarantee uniqueness across multiple application instances or eliminate risks associated with eventual consistency of the DynamoDB secondary index.

A distributed solution would require an atomic database-backed uniqueness mechanism.

### Regression Verification

Pending execution of the complete Maven suite, system tests and repeated concurrency experiments.

### Evidence

- scripts/performance-tests.ps1
- evidence/LO3/batch-08-performance/initial/concurrency-summary.csv
- evidence/LO3/batch-08-performance/initial/duplicate-run-1.csv through duplicate-run-5.csv
- ShipmentRegistrationService.java