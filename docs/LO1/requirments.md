# Requirements Analysis

## System Under Test

CampusShop DataHub Dispatch Manifest Hub is a Java Spring Boot application that processes dispatch manifests received from logistics partners. It validates incoming manifests, obtains parcel tariffs from an external REST service, calculates shipment charges, archives original manifests in S3 and indexes shipment information in DynamoDB.

The original ILP Coursework 2 specification forms the basis of the requirements analysis.

## Functional Requirements

| ID | Requirement | Source |
|---|---|---|
| R01 | Calculate parcel charges using the specified pricing formula. | Section 3.3 |
| R02 | Round individual parcel charges half-up to two decimal places. | Section 3.3 |
| R03 | Reject malformed JSON with HTTP 400. | Section 2.2 |
| R04 | Reject manifests containing invalid or missing required fields. | Section 2.2 |
| R05 | Reject previously registered manifest numbers with HTTP 409. | Section 4.0 |
| R06 | Preserve original manifest bytes, including unknown fields. | Section 4.1 |
| R07 | Retain parcels with unknown tariffs as UNRATED. | Section 3.4 |
| R08 | Continue registration following tariff service timeouts or errors. | Section 3.4 |
| R09 | Calculate the total charge using only rated parcels. | Section 3.4 |
| R10 | Include both rated and unrated parcels in parcelCount. | Section 3.4 |
| R11 | Create exactly one S3 object and one DynamoDB item per successful registration. | Section 4.0 |
| R12 | Remove the archived manifest if the DynamoDB write fails. | Section 4.0 |
| R13 | Retrieve shipment summaries using shipment references. | Section 2.1 |
| R14 | List shipments by carrier in ascending dispatch date order. | Section 4.2 |
| R15 | Retrieve the original archived manifest without modification. | Section 4.1 |
| R16 | Delete the shipment according to the documented deletion policy. | Section 2.1 |
| R17 | Return appropriate HTTP status codes and structured error responses. | Section 2.2 |
| R18 | Use indexed DynamoDB queries rather than scans. | Section 4.2 |
| R19 | Support runtime configuration through environment variables. | Appendix A |
| R20 | Maintain separation of responsibilities between architectural layers. | Section 4.3 |
| R21 | Provide an operational health endpoint. | Section 2.1 |

## Measurable Quality Attributes

Additional quality objectives have been introduced for the Software Testing coursework.

| ID | Attribute | Measurement |
|---|---|---|
| Q01 | Performance | Mean, median and 95th percentile response times. |
| Q02 | Scalability | Throughput under increasing concurrent demand. |
| Q03 | Reliability | Proportion of valid requests completing successfully under controlled test conditions. |
| Q04 | Concurrency safety | Number of duplicate registrations accepted under concurrent requests. |
| Q05 | Recoverability | Proportion of injected database failures followed by successful archive cleanup. |

These objectives supplement the original specification and are not presented as customer-defined performance requirements.

## Qualitative Requirements

Q06: Maintainability. Responsibilities should be clearly separated between controllers, services, clients, mappers and repositories.

Maintainability will be assessed through structured code inspections and supported by automated static analysis.

## Scope

The testing process will examine functional correctness, data integrity, fault tolerance, performance, concurrency safety and maintainability.

Authentication and authorisation are outside the functional scope because the original specification explicitly states that the endpoints are open. This does not establish that the application is suitable for unrestricted production deployment.