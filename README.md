# PatternPDF

A full-stack PDF toolkit (merge, split, rotate, compress, PDF→images, images→PDF) built to demonstrate GoF
design patterns cleanly. PDFs are processed **on the server**, asynchronously: the client submits a job, gets
an ID back, and polls its status.

**Status:** Phase 1 (foundation and six core tools) is complete.

## Run everything

```bash
docker compose up --build
```

| URL                                   | What                                            |
| ------------------------------------- | ----------------------------------------------- |
| http://localhost:3000                 | Web UI                                          |
| http://localhost:8080/swagger-ui.html | API docs (send an `X-Client-Id: <uuid>` header) |
| http://localhost:8080/actuator/health | Health check                                    |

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

| Value   | Where files live                                | Settings                                                                   |
| ------- | ----------------------------------------------- | -------------------------------------------------------------------------- |
| `local` | `STORAGE_ROOT` on disk (default for local dev)  | `STORAGE_ROOT`                                                             |
| `minio` | A MinIO / S3 bucket (default in docker compose) | `MINIO_ENDPOINT`, `MINIO_BUCKET`, `MINIO_ACCESS_KEY`, `MINIO_SECRET_KEY`  |

The bucket is created on start-up if it does not exist. With docker compose, the MinIO console is at
http://localhost:9001. To use MinIO while running the backend locally:

```bash
docker compose up -d postgres minio
STORAGE_TYPE=minio MINIO_ACCESS_KEY=patternpdf MINIO_SECRET_KEY=patternpdf-dev-secret mvn spring-boot:run
```

> MinIO no longer publishes community images to Docker Hub or Quay, so compose and the tests use
> `bitnamilegacy/minio`, a build of the same MinIO server pinned to a release.

## API (Phase 1)

| Method | Path                       | Purpose                                                                                                                  |
| ------ | -------------------------- | ------------------------------------------------------------------------------------------------------------------------ |
| POST   | `/api/files`               | Multipart upload (`files`, one or many). The validation chain runs first; rejections return 422 with a `validator` field |
| GET    | `/api/files/{id}/download` | Download a stored file                                                                                                   |
| GET    | `/api/tools`               | Tools and their option schemas (drives the UI)                                                                           |
| POST   | `/api/jobs`                | `{type, inputFileIds, options}` returns 202 with the queued job                                                          |
| GET    | `/api/jobs/{id}`           | Status, progress, outputs, error                                                                                         |
| POST   | `/api/jobs/{id}/cancel`    | Cancels a queued or processing job; otherwise 409                                                                        |

Errors are RFC 7807 `ProblemDetail`s. Every request must send `X-Client-Id` (a UUID). Files and jobs are
scoped to that ID.

## Layout

```
backend/src/main/java/edu/neu/patternpdf/
  api/              controllers, DTOs, ProblemDetail handler
  application/      PdfFacade
  domain/operation/ PdfOperation, AbstractPdfOperation, the six operations, strategy/, factory/, options/
  domain/command/   OperationCommand, JobExecutor
  domain/job/       Job + JobState and its five states, JobService
  domain/validation/ upload validator chain
  domain/file/      StoredFile, FileCatalog
  infrastructure/   pdf/ (PdfEngine adapter), storage/ (FileStorage), persistence/, config/
frontend/src/       api/, components/, pages/, hooks/, lib/
```
