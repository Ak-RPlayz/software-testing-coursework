# Requirements Traceability Matrix

## Purpose

The traceability matrix establishes a relationship between the system requirements, implementation components and planned testing techniques. Requirements are examined at unit, integration and system levels to provide different forms of assurance.

| Requirement | Level | Component | Planned technique |
|---|---|---|---|
| R01 | Unit | ChargeCalculator | Specification-based and property-based testing |
| R02 | Unit | ChargeCalculator | Boundary value analysis |
| R03 | Integration | ManifestController | Invalid input testing |
| R04 | Integration | ManifestController, DTOs | Equivalence and category partitioning |
| R05 | System | ShipmentRegistrationService, DynamoShipmentRepository | Duplicate and concurrent request testing |
| R06 | Integration | S3ManifestArchive | Byte-for-byte comparison |
| R07 | Unit, Integration | TariffClient, ShipmentRegistrationService | Equivalence partitioning |
| R08 | Integration | RestTariffClient | Fault injection |
| R09 | Unit | ShipmentRegistrationService | Decision table testing |
| R10 | Unit | ShipmentRegistrationService | Property-based testing |
| R11 | System | Registration service and repositories | Persistent storage verification |
| R12 | Integration | ShipmentRegistrationService | Fault injection and interaction verification |
| R13 | System | ShipmentQueryService | Specification-based testing |
| R14 | Integration, System | DynamoShipmentRepository | Ordering and filtering tests |
| R15 | System | ShipmentQueryService, ManifestArchive | Exact byte comparison |
| R16 | System | ShipmentQueryService | State-transition testing |
| R17 | Integration | ProblemReportAdvice | Error partition testing |
| R18 | Unit, Integration | DynamoShipmentRepository | SDK interaction verification |
| R19 | System | Application configuration | Configuration variation testing |
| R20 | Static | All architectural layers | Architecture inspection |
| R21 | System | Actuator | Health endpoint testing |
| Q01 | System | HTTP API | Response time measurement |
| Q02 | System | HTTP API | Load testing |
| Q03 | System | HTTP API | Statistical analysis |
| Q04 | System | Registration service and repositories | Concurrent request testing |
| Q05 | Integration | Registration service and repositories | Controlled failure injection |
| Q06 | Static | Source code | Code inspection and static analysis |

## Testing Levels

### Unit Testing

Unit testing isolates individual components, particularly the pricing calculator, mapper and business logic. This allows faults to be identified without requiring external infrastructure.

### Integration Testing

Integration testing examines interactions between the application and its dependencies. Tests will use both controlled test doubles and LocalStack services to examine AWS SDK behaviour, tariff responses and storage consistency.

### System Testing

System testing exercises the complete application through its public HTTP endpoints in a containerised environment. It evaluates observable behaviour, complete workflows, performance and concurrency.

### Static Testing

Code inspections and automated analysis will assess architectural separation, maintainability and potential defects without executing the application.

## Traceability Status

This matrix represents the planned testing process. Individual test identifiers, execution results and supporting evidence will be recorded as testing progresses.