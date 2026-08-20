# Purpose
This is v3 version, change for:
1. Support DD

| Config value | protocal | main fields |
|---|---|---|
| `tracecontext` | W3C Trace Context | `traceparent`、`tracestate` |
| `baggage` | W3C Baggage | `baggage` |
| `b3` | Zipkin B3 Single | `b3` |
| `b3multi` | Zipkin B3 Multi | `X-B3-TraceId`、`X-B3-SpanId` |
| `jaeger` | Jaeger | `uber-trace-id` |
| `ottrace` | OpenTracing | OpenTracing trace headers |
| `xray` | AWS X-Ray | `X-Amzn-Trace-Id` |
| `xray-lambda` | AWS X-Ray Lambda | Lambda |

# SQS consumer tracing PoC

This Spring Boot service consumes a `String` from SQS with Spring Cloud AWS. It
contains no OpenTelemetry SDK dependency, manual span creation, propagation,
message interceptor, or trace-header parsing. Tracing is supplied exclusively by
the standard OpenTelemetry Java agent.

## Configuration

The consumer and producer must use the same queue and region:

```bash
export SQS_QUEUE_URL=https://sqs.eu-west-1.amazonaws.com/ACCOUNT_ID/my-queue
export AWS_REGION=eu-west-1
```

AWS credentials are discovered by the standard AWS SDK provider chain (for
example environment variables, shared AWS config/credentials, ECS task role, or
EC2 instance profile). Do not put credentials in this project.

The consumer identity and exporter settings are:

```bash
export OTEL_SERVICE_NAME=sqs-consumer
export OTEL_TRACES_EXPORTER=otlp
export OTEL_EXPORTER_OTLP_ENDPOINT=http://localhost:4317
export OTEL_EXPORTER_OTLP_PROTOCOL=grpc
export OTEL_METRICS_EXPORTER=none
export OTEL_LOGS_EXPORTER=none
```

## Build and run locally

```bash
./mvnw clean verify
curl -L -o opentelemetry-javaagent.jar \
  https://github.com/open-telemetry/opentelemetry-java-instrumentation/releases/download/v2.28.1/opentelemetry-javaagent.jar
java -javaagent:./opentelemetry-javaagent.jar -jar target/sqsreceiver-0.0.1-SNAPSHOT.jar
```

Run the producer separately with `OTEL_SERVICE_NAME=sqs-producer`, the same OTLP
endpoint, queue, region, and AWS credential chain. Then send a unique payload:

```bash
TEST_MESSAGE="otel-sqs-test-$(date +%s)"
curl -i -X POST http://localhost:8080/messages \
  -H 'Content-Type: text/plain' --data "$TEST_MESSAGE"
```

Adjust the producer request body if its `/messages` contract uses JSON.

## Container

The multi-stage image builds the application and downloads the pinned standard
agent; the final image contains `/app/application.jar` and
`/app/opentelemetry-javaagent.jar`.

```bash
docker build -t sqs-consumer .
docker run --rm \
  -e SQS_QUEUE_URL -e AWS_REGION \
  -e AWS_ACCESS_KEY_ID -e AWS_SECRET_ACCESS_KEY -e AWS_SESSION_TOKEN \
  -e OTEL_SERVICE_NAME=sqs-consumer \
  -e OTEL_TRACES_EXPORTER=otlp \
  -e OTEL_EXPORTER_OTLP_ENDPOINT=http://host.docker.internal:4317 \
  -e OTEL_EXPORTER_OTLP_PROTOCOL=grpc \
  -e OTEL_METRICS_EXPORTER=none -e OTEL_LOGS_EXPORTER=none \
  sqs-consumer
```

On ECS/EC2, prefer a task role or instance profile instead of passing credential
environment variables.

## Export to AWS X-Ray / CloudWatch

`otel-collector-config.yaml` is an AWS-supported Collector configuration shape:
it accepts OTLP on ports 4317/4318 and exports traces with the `awsxray` exporter.
Run it with the AWS Distro for OpenTelemetry Collector image or binary, supplying
`AWS_REGION` and credentials through its normal AWS credential chain. Point both
applications at its OTLP endpoint.

The consumer role needs these queue actions on the queue ARN:

- `sqs:ReceiveMessage`
- `sqs:DeleteMessage`
- `sqs:ChangeMessageVisibility`
- `sqs:GetQueueAttributes`
- `sqs:GetQueueUrl`

The collector role needs `xray:PutTraceSegments`; `xray:PutTelemetryRecords` is
also commonly granted (the AWS managed `AWSXRayDaemonWriteAccess` policy includes
both). If centralized X-Ray sampling is enabled, also grant
`xray:GetSamplingRules`, `xray:GetSamplingTargets`, and
`xray:GetSamplingStatisticSummaries`. Scope SQS permissions to the queue ARN and
do not embed credentials.

## Verify correlation

Search CloudWatch Application Signals / Transaction Search or X-Ray for the
unique `otel-sqs-test-<timestamp>` operation window. Record the trace ID and
confirm:

- resources/services include `sqs-producer` and `sqs-consumer`;
- an SQS `SendMessage` producer span is present;
- SQS receive/process consumer spans are present;
- messaging destination attributes identify the expected queue;
- the consumer relationship is represented either by parentage or a span link.

Asynchronous messaging need not form a purely synchronous parent-child tree.
Inspect span links as well as parent IDs before deciding correlation failed.

If correlation fails, rerun with `OTEL_JAVAAGENT_DEBUG=true`, inspect the actual
SQS system/message metadata (using AWS CLI or console), and determine first
whether `AWSTraceHeader` was injected and then whether consumer-side AWS SDK
instrumentation extracted it. Do not add manual injection, extraction,
`traceparent` attributes, custom propagators, or `AWSTraceHeader` parsing; this
PoC is intended to measure the stock agent's behavior.
