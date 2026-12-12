# PatternPDF

A full-stack PDF toolkit built to demonstrate GoF design patterns cleanly: merge, split, rotate, compress,
PDF→images, images→PDF, watermark, page numbers, encrypt, remove password, extract text, organize pages,
privacy scan and metadata strip, plus a
**pipeline builder** that chains tools into one job. PDFs are processed **on the server**, asynchronously: the
client submits a job, gets an ID back, and follows it live over Server-Sent Events.

**Status:** Phase 1 (foundation, six core tools), Phase 2 (pipelines, live progress, history and re-run,
result caching, five more tools, MinIO storage) and Phase 3 (page organizer with undo/redo, privacy scan and
metadata strip, expired-file cleanup) are complete.

**Live demo:** https://24-199-103-54.sslip.io (design-pattern showcase: https://24-199-103-54.sslip.io/patterns).
It runs on a single droplet; pushes to `main` redeploy it through `.github/workflows/deploy.yml`, which layers
`docker-compose.prod.yml` (Caddy for HTTPS, internal ports closed) over `docker-compose.yml`.

## Run everything

```bash
docker compose up --build
```

| URL                                    | What                                            |
| -------------------------------------- | ----------------------------------------------- |
| http://localhost:3000                  | Web UI                                          |
| http://localhost:8080/swagger-ui.html  | API docs (send an `X-Client-Id: <uuid>` header) |
| http://localhost:8080/actuator/health  | Health check                                    |
| http://localhost:8080/actuator/metrics | Job, step and operation-duration metrics        |
| http://localhost:9001                  | MinIO console (credentials in `.env.example`)   |

Copy `.env.example` to `.env` to change passwords or ports. To check a running stack end to end:

```bash
scripts/e2e/smoke.sh     # 28 checks: tools, pipeline, SSE, cache, history, re-run, passwords, organize, privacy scan, MinIO, metrics
```

## Local development

Requirements: JDK 21, Maven 3.9+, Node 20+, and Docker (for Postgres and Testcontainers).

```bash
docker compose up -d postgres                 # Postgres 16 on :5432

cd backend && mvn spring-boot:run             # API on :8080 (profile: dev)

cd frontend && npm install && npm run dev     # UI on :5173, proxies /api to :8080
```

Tests and linting:

```bash
cd backend && mvn verify                      # Checkstyle + unit tests + Testcontainers integration test
cd frontend && npm run lint && npm test && npm run build
```

> **Colima / Docker Engine 29+:** Testcontainers needs to find the socket. Run
> `export DOCKER_HOST=unix://$HOME/.colima/default/docker.sock TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock TESTCONTAINERS_RYUK_DISABLED=true`.

## File storage

Uploads and results go through the `FileStorage` interface. Pick the backend with `STORAGE_TYPE`
(`patternpdf.storage.type`):

| Value   | Where files live                                | Settings                                                                 |
| ------- | ----------------------------------------------- | ------------------------------------------------------------------------ |
| `local` | `STORAGE_ROOT` on disk (default for local dev)  | `STORAGE_ROOT`                                                           |
| `minio` | A MinIO / S3 bucket (default in docker compose) | `MINIO_ENDPOINT`, `MINIO_BUCKET`, `MINIO_ACCESS_KEY`, `MINIO_SECRET_KEY` |

The bucket is created on start-up if it does not exist. With docker compose, the MinIO console is at
http://localhost:9001. To use MinIO while running the backend locally:

```bash
docker compose up -d postgres minio
STORAGE_TYPE=minio MINIO_ACCESS_KEY=patternpdf MINIO_SECRET_KEY=patternpdf-dev-secret mvn spring-boot:run
```

> MinIO no longer publishes community images to Docker Hub or Quay, so compose and the tests use
> `bitnamilegacy/minio`, a build of the same MinIO server pinned to a release.

## API

| Method | Path                       | Purpose                                                                                                                                                            |
| ------ | -------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| POST   | `/api/files`               | Multipart upload (`files`, one or many). The validation chain runs first; rejections return 422 with a `validator` field                                           |
| GET    | `/api/files/{id}/download` | Download a stored file                                                                                                                                             |
| GET    | `/api/tools`               | Tools and their option schemas (drives the UI)                                                                                                                     |
| POST   | `/api/jobs`                | `{type, inputFileIds, options}` returns 202 with the queued job                                                                                                    |
| GET    | `/api/jobs/{id}`           | Status, progress, outputs, error                                                                                                                                   |
| POST   | `/api/jobs/{id}/cancel`    | Cancels a queued or processing job; otherwise 409                                                                                                                  |
| GET    | `/api/jobs/{id}/events`    | Server-Sent Events: a `snapshot`, then `progress` / `step-completed` / `completed` / `failed` / `cancelled`. EventSource cannot send headers, so pass `?clientId=` |
| POST   | `/api/pipelines`           | `{inputFileIds, steps:[{type, options}]}` returns 202 with one job; invalid chains return 400 with the failing `step`                                              |
| GET    | `/api/history`             | The client's jobs, newest first (`?limit=`, max 100)                                                                                                               |
| POST   | `/api/jobs/{id}/rerun`     | Re-runs a completed or failed job; 409 otherwise. Passwords are never stored, so send `{secrets: {path: value}}` using the job's `secretOptions`                   |

Errors are RFC 7807 `ProblemDetail`s. Every request must send `X-Client-Id` (a UUID). Files and jobs are
scoped to that ID. Upload with `?allowEncrypted=true` only for the Remove Password tool; otherwise
password-protected PDFs are rejected. Jobs answered from the result cache have `cached: true`.

## Demo script (Phases 2 and 3)

| Step | Do this                                                                                 | Pattern it shows                                                  |
| ---- | --------------------------------------------------------------------------------------- | ----------------------------------------------------------------- |
| 1    | Pipeline page: Merge → Add Watermark → Compress → Encrypt on two PDFs, then run it      | Builder (step checks), Composite (one job)                        |
| 2    | Watch the bar read "Step 2 of 4: Add Watermark" while it runs                           | Observer (SSE + `useJobEvents`)                                   |
| 3    | Add Extract Text, then Compress after it                                                | Builder rejects it: Extract Text must be last                     |
| 4    | Run Compress twice on the same file                                                     | Proxy (second job says "served from cache")                       |
| 5    | `docker compose logs backend`: "Starting… / took … ms / Cache hit"                      | Decorator (logging, timing) and Proxy                             |
| 6    | History: re-run the pipeline; it asks for the password again                            | Command (rebuilt from the job row), State (only completed/failed) |
| 7    | Watermark tool: switch Center / Diagonal / Tiled; Page Numbers: `1`, `Page 1`, `1 of N` | Strategy                                                          |
| 8    | MinIO console at :9001 shows the stored objects                                         | Adapter (`FileStorage` → MinIO)                                   |
| 9    | Organize Pages: upload a PDF, move, rotate and delete pages, undo/redo, then Apply      | Memento (`useUndoRedo`), Template Method (`OrganizeOperation`)    |
| 10   | Privacy Scan on `backend/src/test/resources/samples/with-hidden-data.pdf`, read the .txt | Visitor (`MetadataReportVisitor`)                                 |
| 11   | Strip Metadata on the same file, then Privacy Scan on the result: nothing left          | Visitor (`MetadataStripVisitor`), pipeline of two tools           |

Pattern details, UML and code excerpts are in `docs/patterns.md`.

## Layout

```
backend/src/main/java/edu/neu/patternpdf/
  api/              controllers, DTOs, ProblemDetail handler
  application/      PdfFacade
  domain/operation/ PdfOperation, AbstractPdfOperation, the fourteen operations, strategy/, factory/, options/
  domain/pipeline/  PipelineOperation (Composite), PipelineBuilder
  domain/decorator/ logging, timing, retry decorators and DecoratorChain
  domain/cache/     CachingOperationProxy, ResultCache, CacheKeys
  domain/event/     JobEvent, JobEventPublisher, history and metrics listeners
  domain/command/   OperationCommand, CommandSpec, CommandAssembler, JobExecutor
  domain/job/       Job + JobState and its five states, JobService
  domain/validation/ upload validator chain
  domain/operation/metadata/ Visitor: elements, report and strip visitors
  domain/file/      StoredFile, FileCatalog, FileExpiryJob
  infrastructure/   pdf/ (PdfEngine adapter), storage/ (local + MinIO), persistence/, config/
  api/sse/          SseJobEventListener
scripts/e2e/        smoke test for a running stack
frontend/src/       api/, components/, pages/, hooks/, lib/
```
