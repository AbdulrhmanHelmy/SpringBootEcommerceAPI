# API response and error contract

The success envelope is typed and consists of message and data. HTTP 204 has no response body. Creation endpoints return 201 with Location pointing to the canonical /v1 resource. Registration and account instructions use 202.

An unsuccessful handled request returns a JSON envelope containing code, message, data (null), requestId and violations. Example:

```json
{
  "code": "BAD_REQUEST",
  "message": "Invalid request",
  "data": null,
  "requestId": "11111111-1111-1111-1111-111111111111",
  "violations": [
    {"field": "price", "code": "NotNull"}
  ]
}
```

The server generates a new X-Request-Id for each request and includes it in API errors and request logs. Body validation reports field names and constraint codes; parameter validation reports the parameter name and INVALID_PARAMETER. Rejected values, credentials, request bodies and raw exception details are excluded. Binary/parser errors outside controller validation may have no field violations.

| HTTP | Code | Meaning |
|---|---|---|
| 400 | BAD_REQUEST | Malformed JSON, invalid fields or parameters, invalid account token/image |
| 401 | UNAUTHORIZED | Missing or invalid credentials, revoked or expired session |
| 403 | FORBIDDEN | Insufficient role or ownership |
| 404 | NOT_FOUND | Resource missing |
| 405 | METHOD_NOT_ALLOWED | Unsupported method on a permitted endpoint |
| 406 | NOT_ACCEPTABLE | Unsupported response format |
| 409 | CONFLICT | Domain conflict or database integrity constraint |
| 413 | CONTENT_TOO_LARGE | Upload exceeds configured size |
| 415 | UNSUPPORTED_MEDIA_TYPE | Unsupported request content type |
| 429 | TOO_MANY_REQUESTS | Authentication rate limit, Retry-After header |
| 500 | INTERNAL_SERVER_ERROR | Unexpected failure, neutral client message |
| 502 | BAD_GATEWAY | Image provider operation failed |
| 503 | SERVICE_UNAVAILABLE | Authentication persistence unavailable |

Security filter errors use the same envelope as MVC errors. Framework-level CORS or firewall rejections may occur before application handling and can use their standard response shape. Authentication errors include WWW-Authenticate; errors use no-store cache control. Unexpected exceptions record only the exception type, not the message or stack content. The sample and local/test configurations select Spring Boot Logstash JSON console logging. HTTP logging includes request ID, method, registered route pattern (or unmatched), status and elapsed milliseconds; it excludes raw paths, queries, bodies and headers.
