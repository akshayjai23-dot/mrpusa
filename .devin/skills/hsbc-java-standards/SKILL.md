---
name: hsbc-java-standards
description: HSBC engineering standards for Java services. Apply when writing or reviewing Java code in this repository.
---

# HSBC Java service standards

## Runtime and dependencies
- All services target Java 21 LTS.
- Spring Boot 3.x or later. Spring Boot 2.x is out of support and must not be
  introduced into new work.
- PowerMock is banned. Use Mockito inline mocking with JUnit 5.

## Security
- No credentials, tokens, API keys or connection strings in source, config or
  test fixtures. Use the configured secret store.
- Never log personally identifiable information, account identifiers or card
  numbers. Redact before logging.
- TLS verification must not be disabled. Do not introduce permissive
  `HostnameVerifier` or trust-all `SSLContext` implementations.

## Observability
- Services emit OpenTelemetry traces and metrics.
- Log at INFO for lifecycle events, WARN or ERROR for failures. No debug logging
  of request or response bodies.

## Testing
- New or modified logic requires unit tests.
- Coverage must not decrease in any pull request.
