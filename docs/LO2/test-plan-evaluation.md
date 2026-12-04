# Evaluation of the Test Plan

## Strengths

The test plan is traceable to the requirements identified in LO1, reducing the likelihood of important functionality being omitted.

Testing activities are prioritised using both the consequences of potential failures and the weaknesses identified during baseline testing.

The combination of unit, integration and system testing allows faults to be investigated at different levels. Unit tests isolate individual components, while integration and system tests examine interactions that cannot be adequately evaluated in isolation.

JaCoCo and PIT provide complementary evaluation criteria. Structural coverage identifies unexecuted code, while mutation testing examines whether tests detect changes in behaviour.

## Risks and Mitigation

| Risk | Consequence | Mitigation |
|---|---|---|
| Excessive dependence on mocks | Actual infrastructure faults remain undetected | Supplement mocks with LocalStack integration tests |
| Incomplete operational profile | Performance measurements may not represent real users | Test several workload configurations |
| Incorrect test oracle | Faulty behaviour may incorrectly pass tests | Derive expected outcomes independently from the specification |
| Equivalent mutants | Mutation coverage may underestimate test effectiveness | Investigate surviving mutants |
| Non-deterministic concurrency tests | Intermittent faults may remain undetected | Repeat concurrent experiments |
| Shared test data | Test results may depend on execution order | Isolate test data and use unique identifiers |
| Instrumentation overhead | Performance measurements may be distorted | Control logging levels and measure externally |
| Environment differences | Local results may not generalise to production | Document runtime configuration and limitations |

## Potential Omissions

The original specification does not provide realistic workload distributions, production service-level objectives or expected long-term failure rates.

Consequently, performance and reliability testing will provide evidence under controlled conditions rather than establishing production-level guarantees.

LocalStack does not reproduce every characteristic of AWS infrastructure. In particular, differences in consistency, latency and failure behaviour may limit the generalisability of integration tests.

Authentication and authorisation testing are excluded from the functional scope because the original system explicitly provides open endpoints. This does not remove broader security concerns.

## Evaluation of Adequacy

The test plan is considered appropriate because it combines complementary techniques and prioritises high-risk functionality.

However, achieving structural coverage targets does not establish that all faults have been detected. The plan must therefore be refined using actual results, surviving mutants, discovered defects and limitations encountered during execution.

The final evaluation will distinguish completed activities from proposed activities and document deviations from the original plan.