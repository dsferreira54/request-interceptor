# request-interceptor

Spring Boot application used in the Red Hat Connectivity Link (RHCL) PoC as an **Istio/Envoy External Authorization** service. Envoy calls this app before forwarding traffic to the original destination. In PoC mode it **always allows** requests: it logs what it sees and returns HTTP `200 OK` with headers that Istio can propagate downstream.

## What it does

1. Receives any HTTP request (any method, any path under `/check/**` when used with Istio `pathPrefix: /check`).
2. Logs method, URI, headers, body, and remote address in a structured, readable format.
3. Returns `200 OK` with inspection headers — never blocks (`403` is never returned).

## Run locally

Requirements: Java 17, Maven 3.9+

```bash
mvn spring-boot:run
```

The app listens on port `8080`.

Build a runnable JAR:

```bash
mvn clean package
java -jar target/request-interceptor-0.0.1-SNAPSHOT.jar
```

## Test with curl

```bash
curl -i -X POST http://localhost:8080/check/api \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer meu-token-123" \
  -H "X-Request-ID: 12345" \
  -d '{"name":"David","language":"pt-BR"}'
```

Expected response headers:

```http
HTTP/1.1 200 OK
Content-Type: application/json
X-Inspected-By: request-interceptor
X-Inspection-Result: allowed
X-Request-Interceptor-Mode: always-allow
```

Expected body:

```json
{
  "component": "request-interceptor",
  "mode": "always-allow",
  "decision": "ALLOW",
  "message": "Request intercepted and allowed by request-interceptor",
  "status": 200
}
```

Health check:

```bash
curl -s http://localhost:8080/health
```

## Configuration

| Variable | Default | Description |
|----------|---------|-------------|
| `LOG_SENSITIVE_HEADERS` | `true` | When `false`, masks `authorization`, `cookie`, `set-cookie`, `x-api-key`, and `proxy-authorization` in logs |

## Istio External Authorization flow

```
Client ──► Istio Ingress Gateway / sidecar (Envoy)
              │
              │ ext_authz HTTP call (e.g. POST /check/api)
              ▼
         request-interceptor  ──► 200 OK + X-Inspection-* headers
              │
              │ allowed
              ▼
         Original destination service
```

When `envoyExtAuthzHttp` uses `pathPrefix: /check`, a client call to `POST /api` is forwarded to the auth service as `POST /check/api`, preserving headers and body.

### Conceptual `extensionProviders` (Istio mesh config)

```yaml
extensionProviders:
  - name: request-interceptor-ext-authz
    envoyExtAuthzHttp:
      service: request-interceptor.rhcl-item30.svc.cluster.local
      port: 8080
      pathPrefix: /check
      includeRequestHeadersInCheck:
        - authorization
        - content-type
        - x-request-id
      headersToUpstreamOnAllow:
        - x-inspected-by
        - x-inspection-result
        - x-request-interceptor-mode
```

### Conceptual `AuthorizationPolicy` (CUSTOM action)

```yaml
apiVersion: security.istio.io/v1
kind: AuthorizationPolicy
metadata:
  name: hello-world-ext-authz
  namespace: rhcl-item30
spec:
  selector:
    matchLabels:
      app: hello-world
  action: CUSTOM
  provider:
    name: request-interceptor-ext-authz
  rules:
    - to:
        - operation:
            paths: ["/*"]
```

> OpenShift routes, RHCL bindings, and live Istio manifests are managed outside this app repository.

## Container image

```bash
podman build -f Containerfile -t request-interceptor:latest .
```

## Kubernetes manifests

Simple manifests are under `k8s/` (`deployment.yaml`, `service.yaml`) for namespace `rhcl-item30`.

## Project layout

```
src/main/java/com/redhat/poc/requestinterceptor/
  RequestInterceptorApplication.java   # Spring Boot entry point
  RequestInterceptorController.java  # Catch-all /check/** + /health
  StartupLogger.java               # Banner on startup
  RequestLogService.java           # Structured request logging
  HeaderSanitizer.java             # Sensitive header masking
```
