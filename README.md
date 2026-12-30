# Peer Tutoring Exchange (Lab 02 + Lab 03)

A Spring Boot REST API for a directory of tutors (**TutorProfile**) and their tutoring offers (**TutoringOffer**, exposed as *listings*). Each listing describes what a tutor will teach and the intended learner level. One profile can own many listings, and every listing must refer to an existing profile.

Lab 03 builds on Lab 02 and adds:
- request validation on every endpoint
- database pagination on all five collection routes
- custom exceptions
- a single global error handler

All Lab 02 routes and method names are unchanged.

- Base package: `edu.sst.peertutoringexchange`
- Entry point: `edu.sst.peertutoringexchange.PeerTutoringExchangeApplication`
- Stack: Java 21, Spring Boot 3.5, Spring Web, Spring Data JPA (Hibernate), Bean Validation (`spring-boot-starter-validation`), H2 database (file mode)

## Project structure

```
src/main/java/edu/sst/peertutoringexchange
├── PeerTutoringExchangeApplication.java
├── controller   TutorProfileController, TutoringOfferController
├── service      TutorProfileService, TutoringOfferService, Paging (shared paging rules)
├── repository   TutorProfileRepository, TutoringOfferRepository
├── entity       TutorProfile, TutoringOffer
├── dto          <Entity>CreateRequest / ReplaceRequest / PatchRequest / Response,
│                TutorProfilePageResponse, TutoringOfferPageResponse, ErrorResponse
├── exception    TutorProfileNotFoundException, TutoringOfferNotFoundException,
│                DuplicateTutorProfileEmailException, InvalidRequestException, GlobalExceptionHandler
├── validation   @TrimmedLength (length after trimming) + its validator
└── config       JacksonConfig (rejects numbers/booleans sent where text is expected)
src/test/java/...  PeerTutoringExchangeApiTests, GlobalExceptionHandlerCatchAllTests, PeerTutoringExchangeApplicationTests
postman/peer-tutoring-exchange.postman_collection.json
```

## Setup

Requirements: **JDK 21**. Maven does not need to be installed, because the Maven Wrapper is included.

```bash
# build and run all tests
./mvnw clean package          # Windows: mvnw.cmd clean package

# run the tests only
./mvnw test

# start the API on http://localhost:8080
./mvnw spring-boot:run        # or: java -jar target/peer-tutoring-exchange-0.0.1-SNAPSHOT.jar
```

## Database

The application uses the **H2 relational database in file mode**, so no separate database server is needed.

| Setting | Value |
|---|---|
| JDBC URL | `jdbc:h2:file:./data/peer-tutoring-exchange` |
| User / password | `sa` / *(empty)* |
| Schema | Created and updated by Hibernate (`spring.jpa.hibernate.ddl-auto=update`) |

- The database file is created in `./data/` (relative to the directory the app is started from) on first start. Rows are kept across restarts.
- To start from an empty database, stop the app and delete the `data/` folder.
- `data/` is git-ignored.
- The tests use separate in-memory databases, so they never touch your data.

| Table | Columns |
|---|---|
| `tutor_profile` | `id` (identity PK), `name`, `email` (**unique constraint**), `bio` |
| `tutor_profile_tag` | `profile_id` → `tutor_profile.id`, `tag`, `tag_order` |
| `tutoring_offer` | `id` (identity PK), `title`, `description`, `tutor_id` → `tutor_profile.id` (NOT NULL FK) |
| `tutoring_offer_tag` | `offer_id` → `tutoring_offer.id`, `tag`, `tag_order` |

The profile–listing relationship is a JPA `@ManyToOne` field named `owner` on `TutoringOffer` (join column `tutor_id`).

## Endpoints

### Tutor profiles: `/api/profiles`

| HTTP | Path | Java method | Validated | Success |
|---|---|---|---|---|
| POST | `/api/profiles` | `create` | `TutorProfileCreateRequest` | 201 `TutorProfileResponse` |
| GET | `/api/profiles?page=&size=` | `findAll` | page, size | 200 `TutorProfilePageResponse` |
| GET | `/api/profiles/{id}` | `findById` | positive `id` | 200 `TutorProfileResponse` |
| PUT | `/api/profiles/{id}` | `replace` | positive `id` + `TutorProfileReplaceRequest` | 200 `TutorProfileResponse` |
| PATCH | `/api/profiles/{id}` | `patch` | positive `id` + `TutorProfilePatchRequest` | 200 `TutorProfileResponse` |
| GET | `/api/profiles/search?tag=&page=&size=` | `searchByTag` | tag, page, size | 200 `TutorProfilePageResponse` |

### Tutoring offers (listings): `/api/listings`

| HTTP | Path | Java method | Validated | Success |
|---|---|---|---|---|
| POST | `/api/listings` | `create` | `TutoringOfferCreateRequest` | 201 `TutoringOfferResponse` |
| GET | `/api/listings?page=&size=` | `findAll` | page, size | 200 `TutoringOfferPageResponse` |
| GET | `/api/listings/{id}` | `findById` | positive `id` | 200 `TutoringOfferResponse` |
| PUT | `/api/listings/{id}` | `replace` | positive `id` + `TutoringOfferReplaceRequest` | 200 `TutoringOfferResponse` |
| PATCH | `/api/listings/{id}` | `patch` | positive `id` + `TutoringOfferPatchRequest` | 200 `TutoringOfferResponse` |
| GET | `/api/listings/search?tag=&page=&size=` | `searchByTag` | tag, page, size | 200 `TutoringOfferPageResponse` |
| GET | `/api/listings/by-owner/{ownerId}?page=&size=` | `findByOwnerId` | positive `ownerId`, page, size | 200 `TutoringOfferPageResponse` |

### Endpoint examples

```bash
# Create a profile and a listing
curl -X POST http://localhost:8080/api/profiles -H "Content-Type: application/json" \
  -d '{"name":"Asha Rao","email":"asha@example.test","bio":"Teaches Java to beginners","tags":["java"]}'
curl -X POST http://localhost:8080/api/listings -H "Content-Type: application/json" \
  -d '{"title":"Java collections practice","description":"Beginner exercises on lists and maps","tags":["collections"],"ownerId":1}'

# Paged collections (page is zero-based; defaults page=0, size=10)
curl "http://localhost:8080/api/profiles?page=0&size=2"
curl "http://localhost:8080/api/profiles/search?tag=JAVA"
curl "http://localhost:8080/api/listings/by-owner/1?page=0&size=5"

# Replace (full state) and patch (only the supplied fields)
curl -X PUT http://localhost:8080/api/listings/1 -H "Content-Type: application/json" \
  -d '{"title":"Java collections practice","description":"Beginner exercises on lists, sets and maps","tags":["collections","java"],"ownerId":1}'
curl -X PATCH http://localhost:8080/api/profiles/1 -H "Content-Type: application/json" \
  -d '{"bio":"Teaches Java and OOP to beginners"}'
```

## Validation (Lab 03)

Request bodies of POST, PUT and PATCH carry `@Valid`. Path variables and query parameters carry Jakarta constraints directly on the controller parameters. An invalid request is rejected with **400 before the service runs**, so no data changes.

### Field rules

| Data | DTO fields | Rule |
|---|---|---|
| Tutor name / offer title | `name`, `title` | Required, not blank, **2–100 characters after trimming** |
| Contact email | `email` | Required, valid email format, at most 254 characters |
| Bio / topic and learner level | `bio`, `description` | Required, not blank, **5–1000 characters after trimming** |
| Subject / topic tags | `tags` | **Array required**, 0–10 tags. Each tag is not blank and **1–40 characters after trimming** |
| Owner ID | `ownerId` | Required on listing create and replace. Positive integer |

- "After trimming" is enforced by the custom Bean Validation constraint `@TrimmedLength(min, max)`. It is used together with `@NotBlank`, which reports blank values.
- Tag elements are validated as nested values (`List<@NotBlank @TrimmedLength(min = 1, max = 40) String>`). Errors name the element, for example `tags[1]`.
- Wrong JSON types are rejected rather than coerced:
  - `"ownerId": "1"`, `"ownerId": 1.5` and `"name": 123` are rejected (`application.properties` and `JacksonConfig`).
  - `"tags": "java"` (not an array) is rejected.

### Create, replace and patch DTOs

| DTO | Behaviour |
|---|---|
| `TutorProfileCreateRequest` / `TutoringOfferCreateRequest` | Every editable detail is required (listing: plus `ownerId`) |
| `TutorProfileReplaceRequest` / `TutoringOfferReplaceRequest` | Full replacement with the same rules as create |
| `TutorProfilePatchRequest` / `TutoringOfferPatchRequest` | Only supplied fields are validated and changed |

**PATCH rules:**

| What the client sends | Result |
|---|---|
| Field omitted | The stored value is kept |
| Field with a value | Validated with the create rules, then applied |
| Field with explicit `null` | **400**. Every detail is required, so it cannot be nulled (e.g. `{"name": null}` → `errors.name = "must not be null or blank"`) |
| `"tags": []` | **Clears** the tags (200) |
| `{}` (empty object) | Valid no-op, returns the unchanged record (200) |

To tell "omitted" apart from "explicit null", the patch DTOs are classes with `Optional<...>` fields:
- Jackson leaves an omitted field as `null`.
- Jackson turns an explicit JSON `null` into `Optional.empty()`.
- Constraints on the `Optional`'s element (`Optional<@NotBlank ... String>`) then reject the empty value.

### Path and query parameters

| Parameter | Rule |
|---|---|
| `id`, `ownerId` (path) | Positive (`@Positive`). Non-numeric values are 400 |
| `page` | Default `0`, minimum `0` |
| `size` | Default `10`, range `1`–`100` |
| `tag` (search routes) | Required, not blank, 1–40 characters after trimming. It is trimmed before searching |

A syntactically valid `ownerId` that does not exist is **404**, not an empty page.

The services check the same paging and ID rules again and throw `InvalidRequestException` (400) if invalid values ever reach them.

## Pagination (Lab 03)

`TutorProfilePageResponse` and `TutoringOfferPageResponse` have the same shape:

| JSON property | Type | Meaning |
|---|---|---|
| `content` | array | The existing response DTOs for the requested page |
| `page` | integer | Zero-based page index |
| `size` | integer | Requested page size |
| `totalElements` | long | Total matching records across all pages |
| `totalPages` | integer | Total matching pages (0 when no matches) |
| `first` / `last` | boolean | First / last page flags. Both are `true` when there are no matches |

**How it works:**
- Paging happens in the database. Every collection query takes a `Pageable` sorted by **`id` ascending**, and filtering happens before paging.
- The services map the `Page` into the page DTO.
- An out-of-range page returns **200** with empty `content` and the correct totals. This includes a page whose offset is too large for the database to address.

| Repository | Method | Returns |
|---|---|---|
| `TutorProfileRepository` | `findAll(Pageable)` (inherited) | `Page<TutorProfile>` |
| `TutorProfileRepository` | `findDistinctByTag(String tag, Pageable)` | `Page<TutorProfile>` |
| `TutorProfileRepository` | `findByEmailIgnoreCase(String email)` | `Optional<TutorProfile>` |
| `TutoringOfferRepository` | `findAll(Pageable)` (inherited) | `Page<TutoringOffer>` |
| `TutoringOfferRepository` | `findDistinctByTag(String tag, Pageable)` | `Page<TutoringOffer>` |
| `TutoringOfferRepository` | `findByOwner_Id(Long ownerId, Pageable)` | `Page<TutoringOffer>` |

Tag search is JPQL with a bound parameter: `select distinct p from TutorProfile p join p.tags t where lower(t) = lower(:tag)`.
- It matches a **complete** tag without regard to case, so `jav` does not match `java`.
- It has an explicit `countQuery` (`select count(distinct p) ...`), so `totalElements` counts each record once.

## Error handling (Lab 03)

Every error returns an `ErrorResponse`:

```json
{"status": 400, "message": "Validation failed", "path": "/api/profiles",
 "errors": {"email": "must be a well-formed email address", "tags[1]": "must not be blank"}}
```

`errors` maps field or parameter names to messages and is `{}` for errors that are not about a field. If one field breaks several rules, the messages are joined with `; `.

### Custom exceptions (`edu.sst.peertutoringexchange.exception`)

All extend `RuntimeException` and carry a meaningful message.

| Exception | Raised when | HTTP |
|---|---|---|
| `TutorProfileNotFoundException` | A requested profile or owner ID does not exist | 404 |
| `TutoringOfferNotFoundException` | A requested offer ID does not exist | 404 |
| `DuplicateTutorProfileEmailException` | The contact email already belongs to another profile | 409 |
| `InvalidRequestException` | The service detects invalid values (paging, IDs, tag, a null PATCH value) | 400 |

**Email uniqueness:**
- Emails are stored trimmed and in lower case. The column has a database **unique constraint**.
- The service checks `findByEmailIgnoreCase` first (on create, PUT and PATCH, ignoring the profile itself). It also flushes inside the transaction, so a database unique-constraint violation (for example two requests racing) is translated to `DuplicateTutorProfileEmailException`.
- All writes are `@Transactional`, so a failed request rolls back and leaves stored data unchanged.

### `GlobalExceptionHandler` (`@RestControllerAdvice`)

| Handler method | Handles | HTTP |
|---|---|---|
| `handleTutorProfileNotFound` | `TutorProfileNotFoundException` | 404 |
| `handleTutoringOfferNotFound` | `TutoringOfferNotFoundException` | 404 |
| `handleDuplicateTutorProfileEmail` | `DuplicateTutorProfileEmailException` | 409 |
| `handleInvalidRequest` | `InvalidRequestException` | 400 |
| `handleBodyValidation` | `MethodArgumentNotValidException` (POST bodies) | 400 |
| `handleParameterValidation` | `ConstraintViolationException`, `HandlerMethodValidationException` (path/query parameters, and PUT/PATCH bodies validated together with the `id`) | 400 |
| `handleMalformedRequest` | `HttpMessageNotReadableException` (malformed JSON, missing body, wrong JSON type), `MethodArgumentTypeMismatchException`, `MissingServletRequestParameterException` | 400 |
| `handleMethodNotAllowed` | `HttpRequestMethodNotSupportedException` (keeps the `Allow` header) | 405 |
| `handleUnsupportedMediaType` | `HttpMediaTypeNotSupportedException` | 415 |
| `handleNotAcceptable` | `HttpMediaTypeNotAcceptableException` | 406 |
| `handleNoResourceFound` | `NoResourceFoundException` (unknown URL) | 404 |
| `handleErrorResponseException` | Other framework `ErrorResponseException`s, which keep their own status | their status |
| `catchAll` | `Exception` | 500 |

`catchAll` logs the cause server-side and returns only `{"status":500,"message":"Internal server error","path":...,"errors":{}}`, with no internal details.

## DTO decisions

- **DTOs only at the controller boundary.** Controllers accept request DTOs and return response, page or error DTOs. Entities stay in the service and repository layers, and the services map between them inside a transaction.
- **No `id` in request DTOs.** IDs are generated by the database and taken from the URL on updates, so they can never change.
- **Separate create, replace and patch DTOs.** Each operation has different required-field rules, so each has its own annotations.
- **Field names are unchanged from Lab 02.** Profile: `name`, `email`, `bio`, `tags`. Listing: `title`, `description` (topic and learner level), `tags`, `ownerId`.
- **Normalization.** Text is trimmed. Email is stored in lower case. Tags are trimmed, and repeats that differ only by case are dropped.

## Verification results

### Automated tests: `./mvnw clean package`

```
Tests run: 1,  Failures: 0, Errors: 0 -- GlobalExceptionHandlerCatchAllTests
Tests run: 10, Failures: 0, Errors: 0 -- PeerTutoringExchangeApiTests
Tests run: 1,  Failures: 0, Errors: 0 -- PeerTutoringExchangeApplicationTests
Tests run: 12, Failures: 0, Errors: 0, Skipped: 0 -- BUILD SUCCESS
```

`PeerTutoringExchangeApiTests` runs against the full application and covers:
- valid Lab 02 requests (the Asha Rao sample, PUT, and PATCH preserving the other fields)
- invalid POST, PUT and PATCH, including explicit `null`, with data checked as unchanged afterwards
- invalid IDs and paging
- all five paginated routes, including the order, totals and flags
- empty and out-of-range pages
- missing resources and duplicate email
- malformed JSON, wrong types, a missing body or parameter, 405, 415 and an unknown URL

`GlobalExceptionHandlerCatchAllTests` simulates an unexpected exception from the service. It checks for the safe 500 body and that the exception's text does not leak.

### Postman collection run (newman), empty database

```
requests 48 executed, 0 failed  ·  assertions 73 executed, 0 failed
```

### Manual run against the packaged app (empty database)

| Request | Result |
|---|---|
| `POST /api/profiles` Asha Rao, tag `java` | **201** `{"id":1,"name":"Asha Rao","email":"asha@example.test","bio":"Teaches Java to beginners","tags":["java"]}` |
| `POST /api/listings` Java collections practice, `ownerId` 1 | **201** `{"id":1,...,"tags":["collections"],"ownerId":1}` |
| `PATCH /api/profiles/1` `{"bio":"Teaches Java and OOP to beginners"}` | **200** only `bio` changed |
| `PATCH /api/profiles/3` `{}` / `{"tags":[]}` | **200** unchanged / **200** `"tags":[]` |
| `GET /api/profiles?page=0&size=2` | **200** 2 profiles, `"page":0,"size":2,"totalElements":3,"totalPages":2,"first":true,"last":false` |
| `GET /api/profiles/search?tag=java` | **200** Asha and Ravi (Ravi created with `JAVA`), `"totalElements":2` |
| `GET /api/listings` | **200** 2 listings, `"size":10,"totalPages":1` |
| `GET /api/listings/search?tag=JaVa&size=1` | **200** `Streams workshop`, `"totalElements":1` |
| `GET /api/listings/by-owner/1?page=0&size=1` | **200** listing 1, `"totalElements":2,"totalPages":2,"last":false` |
| `GET /api/profiles/search?tag=rust` | **200** `{"content":[],"page":0,"size":10,"totalElements":0,"totalPages":0,"first":true,"last":true}` |
| `GET /api/listings/by-owner/3` (owner without listings) | **200** empty page |
| `GET /api/profiles?page=5&size=10` | **200** `{"content":[],"page":5,"size":10,"totalElements":3,"totalPages":1,"first":false,"last":true}` |
| `POST /api/profiles` `{"name":" A ","email":"not-an-email","bio":"   ","tags":["ok","  "]}` | **400** `errors`: `bio` must not be blank, `email` must be a well-formed email address, `name` must be between 2 and 100 characters after trimming, `tags[1]` must not be blank |
| `POST /api/listings` without `ownerId` | **400** `{"ownerId":"must not be null"}` |
| `PUT /api/profiles/1` without `tags` | **400** `{"tags":"must not be null"}` |
| `PATCH /api/profiles/1` `{"name":null}` | **400** `{"name":"must not be null or blank"}` |
| `PATCH /api/listings/1` `{"ownerId":null,"tags":[11 tags]}` | **400** `{"ownerId":"must not be null","tags":"size must be between 0 and 10"}` |
| `GET /api/profiles/0` | **400** `{"id":"must be greater than 0"}` |
| `GET /api/listings/abc` | **400** `{"id":"must be a valid Long"}` |
| `GET /api/listings?page=-1&size=101` | **400** `{"page":"must be greater than or equal to 0","size":"must be less than or equal to 100"}` |
| `GET /api/listings/search?tag=%20%20` | **400** `{"tag":"must not be blank"}` |
| `GET /api/profiles/999` / `GET /api/listings/999` | **404** `Tutor profile 999 not found` / `Tutoring offer 999 not found` |
| `GET /api/listings/by-owner/999` | **404** `Tutor profile 999 not found` |
| `POST /api/listings` with `ownerId` 999 | **404** `Tutor profile 999 not found` |
| `POST /api/profiles` with `ASHA@example.test` | **409** `Contact email asha@example.test is already used by another profile` |
| `PATCH /api/profiles/2` `{"email":"asha@example.test"}` | **409** same message |
| `POST /api/profiles` with broken JSON | **400** `Malformed JSON request body`, `errors: {}` |
| `POST /api/listings` `"ownerId":"one"` / `POST /api/profiles` `"name":123` | **400** `{"ownerId":"has an invalid type or value"}` / `{"name":"has an invalid type or value"}` |
| `GET /api/profiles/search` (no tag) | **400** `Missing required parameter 'tag'`, `{"tag":"is required"}` |
| `DELETE /api/profiles/1` | **405** `Method DELETE is not supported for this path` |
| `POST /api/profiles` with `Content-Type: text/plain` | **415** `Content type text/plain;charset=UTF-8 is not supported; use application/json` |
| `GET /api/profiles/1`, `GET /api/profiles/2` after all failures | **200** last valid state, so nothing was changed by the rejected requests |

## Postman collection

Import `postman/peer-tutoring-exchange.postman_collection.json` into Postman. The `baseUrl` variable defaults to `http://localhost:8080`.

To run it:
1. Delete `data/`.
2. Start the app.
3. Run the whole collection in order with the Collection Runner. Its folders are:
   1. Valid Lab 02 requests
   2. Five paginated routes
   3. Empty and out-of-range results
   4. Invalid POST/PUT/PATCH
   5. Invalid ID and paging
   6. Missing resources
   7. Duplicate email
   8. Malformed requests and framework errors
   9. Data unchanged after failures

Each request tests its expected status code (shown in its name). Error requests also check the `ErrorResponse` shape. From the command line you can run `npx newman run postman/peer-tutoring-exchange.postman_collection.json`.
