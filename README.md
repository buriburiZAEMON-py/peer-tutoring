# Peer Tutoring Exchange (Lab 02)

A Spring Boot REST API for a directory of tutors (**TutorProfile**) and their tutoring offers (**TutoringOffer**, exposed as *listings*). Each listing describes what a tutor will teach and the intended learner level. One profile can own many listings, and every listing must refer to an existing profile.

- Base package: `edu.sst.peertutoringexchange`
- Entry point: `edu.sst.peertutoringexchange.PeerTutoringExchangeApplication`
- Stack: Java 21, Spring Boot 3.5, Spring Web, Spring Data JPA (Hibernate), Bean Validation, H2 database (file mode)

## Project structure

```
src/main/java/edu/sst/peertutoringexchange
├── PeerTutoringExchangeApplication.java
├── controller   TutorProfileController, TutoringOfferController
├── service      TutorProfileService, TutoringOfferService
├── repository   TutorProfileRepository, TutoringOfferRepository
├── entity       TutorProfile, TutoringOffer
└── dto          <Entity>CreateRequest / ReplaceRequest / PatchRequest / Response
postman/peer-tutoring-exchange.postman_collection.json
```

## Setup

Requirements: **JDK 21**. Maven does not need to be installed, because the Maven Wrapper is included.

```bash
# build and run the context test
./mvnw clean package          # Windows: mvnw.cmd clean package

# start the API on http://localhost:8080
./mvnw spring-boot:run        # or: java -jar target/peer-tutoring-exchange-0.0.1-SNAPSHOT.jar
```

## Database

The application uses the **H2 relational database in file mode**, so no separate database server is needed:

| Setting | Value |
|---|---|
| JDBC URL | `jdbc:h2:file:./data/peer-tutoring-exchange` |
| User / password | `sa` / *(empty)* |
| Schema | created and updated by Hibernate (`spring.jpa.hibernate.ddl-auto=update`) |

- The database file is created in `./data/` (relative to the directory the app is started from) on first start. Rows are kept across restarts.
- To start from an empty database, stop the app and delete the `data/` folder.
- The `data/` folder is git-ignored.
- The context test uses a separate in-memory database, so `./mvnw package` never touches your data.

Tables:

| Table | Columns |
|---|---|
| `tutor_profile` | `id` (identity PK), `name`, `email` (**unique**), `bio` |
| `tutor_profile_tag` | `profile_id` → `tutor_profile.id`, `tag`, `tag_order` |
| `tutoring_offer` | `id` (identity PK), `title`, `description`, `tutor_id` → `tutor_profile.id` (NOT NULL FK) |
| `tutoring_offer_tag` | `offer_id` → `tutoring_offer.id`, `tag`, `tag_order` |

The profile–listing relationship is a JPA `@ManyToOne` field named `owner` on `TutoringOffer` (join column `tutor_id`).

## Endpoints

### Tutor profiles: `/api/profiles`

| HTTP | Path | Java method | Success |
|---|---|---|---|
| POST | `/api/profiles` | `create` | 201 |
| GET | `/api/profiles` | `findAll` | 200 |
| GET | `/api/profiles/{id}` | `findById` | 200 |
| PUT | `/api/profiles/{id}` | `replace` | 200 |
| PATCH | `/api/profiles/{id}` | `patch` | 200 |
| GET | `/api/profiles/search?tag={tag}` | `searchByTag` | 200 |

### Tutoring offers (listings): `/api/listings`

| HTTP | Path | Java method | Success |
|---|---|---|---|
| POST | `/api/listings` | `create` | 201 |
| GET | `/api/listings` | `findAll` | 200 |
| GET | `/api/listings/{id}` | `findById` | 200 |
| PUT | `/api/listings/{id}` | `replace` | 200 |
| PATCH | `/api/listings/{id}` | `patch` | 200 |
| GET | `/api/listings/search?tag={tag}` | `searchByTag` | 200 |
| GET | `/api/listings/by-owner/{ownerId}` | `findByOwnerId` | 200 |

### Status codes

| Code | When |
|---|---|
| 201 | A record was created |
| 200 | Reads and updates. A list or search with no matches returns `[]` |
| 400 | Invalid input: failed validation, malformed JSON, a non-numeric ID, or a missing or blank `tag` |
| 404 | The record does not exist, or the `ownerId` refers to a profile that does not exist |
| 409 | The contact email is already used by another profile |

There is no global error handler, which is outside this lab's scope. Services throw `ResponseStatusException`, and Spring Boot's default error response is returned. It includes `message`, and for validation errors the failing fields in `errors`.

### Endpoint examples

```bash
# Create a profile
curl -X POST http://localhost:8080/api/profiles -H "Content-Type: application/json" \
  -d '{"name":"Asha Rao","email":"asha@example.test","bio":"Teaches Java to beginners","tags":["java"]}'
# 201 {"id":1,"name":"Asha Rao","email":"asha@example.test","bio":"Teaches Java to beginners","tags":["java"]}

# Create a listing owned by profile 1
curl -X POST http://localhost:8080/api/listings -H "Content-Type: application/json" \
  -d '{"title":"Java collections practice","description":"Beginner exercises on lists and maps","tags":["collections"],"ownerId":1}'
# 201 {"id":1,"title":"Java collections practice","description":"Beginner exercises on lists and maps","tags":["collections"],"ownerId":1}

# Search by tag (whole tag, case-insensitive)
curl "http://localhost:8080/api/profiles/search?tag=JAVA"
curl "http://localhost:8080/api/listings/search?tag=collections"

# Listings of one tutor
curl http://localhost:8080/api/listings/by-owner/1

# Replace (full state) and patch (only the supplied fields)
curl -X PUT http://localhost:8080/api/listings/1 -H "Content-Type: application/json" \
  -d '{"title":"Java collections practice","description":"Beginner exercises on lists, sets and maps","tags":["collections","java"],"ownerId":1}'
curl -X PATCH http://localhost:8080/api/profiles/1 -H "Content-Type: application/json" \
  -d '{"bio":"Teaches Java and OOP to beginners"}'
```

## DTO decisions

All DTOs are Java records in `edu.sst.peertutoringexchange.dto`. Controllers accept only request DTOs and return only response DTOs. Entities stay in the service and repository layers, and the services map between the two inside a transaction.

| DTO | Fields | Rules |
|---|---|---|
| `TutorProfileCreateRequest` | `name`, `email`, `bio`, `tags` | `name`, `email` and `bio` are required (not blank). `email` must be well-formed. `tags` is optional (defaults to `[]`) |
| `TutorProfileReplaceRequest` | `name`, `email`, `bio`, `tags` | The full editable state: every field is required. `tags` must be present but may be `[]` |
| `TutorProfilePatchRequest` | `name`, `email`, `bio`, `tags` | Every field is optional. A supplied field is validated like on create |
| `TutorProfileResponse` | `id`, `name`, `email`, `bio`, `tags` | |
| `TutoringOfferCreateRequest` | `title`, `description`, `tags`, `ownerId` | `title`, `description` and `ownerId` are required. `tags` is optional |
| `TutoringOfferReplaceRequest` | `title`, `description`, `tags`, `ownerId` | The full editable state: every field is required |
| `TutoringOfferPatchRequest` | `title`, `description`, `tags`, `ownerId` | Every field is optional. A supplied field is validated like on create |
| `TutoringOfferResponse` | `id`, `title`, `description`, `tags`, `ownerId` | `ownerId` is the owning tutor profile's ID |

Design notes:

- **No `id` in request DTOs.** IDs are generated by the database and taken from the URL on updates, so a client can never change them.
- **Separate DTOs per operation.** Create, replace and patch have different "required" rules. Separate records keep those rules as plain validation annotations instead of runtime branching.
- **The listing references its owner by `ownerId`**, not by a nested profile object. The service loads the profile and returns 404 if it does not exist. That check happens on create, replace, and a patch that changes `ownerId`, as well as in `by-owner` lookups.
- **The description covers both the topic and the learner level.** In the sample this is "Beginner exercises on lists and maps", so a listing has one `description` field.
- **Normalization.** Text fields are trimmed. Emails are trimmed and stored in lower case, so the unique constraint is effectively case-insensitive. The service also checks `findByEmailIgnoreCase` before saving. Tags are trimmed, and repeats that differ only by case are dropped, keeping the first spelling. Otherwise tags keep their original case and order.
- **Limits.** `name` ≤ 100, `email` ≤ 254, `bio` and `description` ≤ 1000, `title` ≤ 150, at most 20 tags of ≤ 50 characters each.

### Update rules: PUT and PATCH

- **PUT** replaces the full editable state. A missing or blank required field gives 400.
- **PATCH** changes only the fields that are supplied. All other fields keep their stored values.
- **Explicit `null` in PATCH** is treated the same as leaving the field out: the stored value is unchanged. No field can be cleared to null, because every field is mandatory on the entity. To remove all tags, send `"tags": []`.
- A supplied blank string (for example `"name": "   "`) is rejected with 400.
- Changing the email via PUT or PATCH to an email used by another profile gives 409. Keeping a profile's own email is allowed.
- Neither PUT nor PATCH changes the generated `id`.

## Repositories

Both repositories extend `JpaRepository<Entity, Long>` and reuse the inherited `save`, `findById` and `findAll`.

| Repository | Method | Implementation |
|---|---|---|
| `TutorProfileRepository` | `findByEmailIgnoreCase(String email)` | Derived query, used for the 409 check |
| `TutorProfileRepository` | `findDistinctByTag(String tag)` | JPQL: `select distinct p from TutorProfile p join p.tags t where lower(t) = lower(:tag)` |
| `TutoringOfferRepository` | `findDistinctByTag(String tag)` | JPQL: `select distinct o from TutoringOffer o join o.tags t where lower(t) = lower(:tag)` |
| `TutoringOfferRepository` | `findByOwner_Id(Long ownerId)` | Derived query on the `owner` relationship |

Tag search matches a **complete** tag without regard to case (`jav` does not match `java`). It uses a bound parameter and returns each record once. The service checks that the owner profile exists before calling `findByOwner_Id`.

## Verification results

The requests below were run in order against the packaged application, starting from an empty database. The same sequence is in the Postman collection. Responses are copied from the run, with error bodies shortened to `status` and `message`.

### Sample walk-through

| Request | Result |
|---|---|
| `POST /api/profiles` Asha Rao, `asha@example.test`, "Teaches Java to beginners", tag `java` | **201** `{"id":1,"name":"Asha Rao","email":"asha@example.test","bio":"Teaches Java to beginners","tags":["java"]}` |
| `POST /api/listings` "Java collections practice", "Beginner exercises on lists and maps", tag `collections`, `ownerId` 1 | **201** `{"id":1,"title":"Java collections practice","description":"Beginner exercises on lists and maps","tags":["collections"],"ownerId":1}` |
| `GET /api/profiles/search?tag=java` | **200** `[{"id":1,"name":"Asha Rao",...}]` |
| `GET /api/listings/search?tag=collections` | **200** `[{"id":1,"title":"Java collections practice",...}]` |
| `GET /api/listings/by-owner/1` (the listing through its owner) | **200** `[{"id":1,"title":"Java collections practice",...,"ownerId":1}]` |

### Both modules: create, list, retrieve, replace, patch, search

| Request | Result |
|---|---|
| `POST /api/profiles` Ravi Kumar, tags `math`, `Statistics` | **201** id 2 |
| `GET /api/profiles` | **200** both profiles, with DTO fields `id,name,email,bio,tags` |
| `GET /api/profiles/1`, `GET /api/listings`, `GET /api/listings/1` | **200** DTO fields only. A listing has `id,title,description,tags,ownerId` |
| `PUT /api/profiles/2` full state with new email `ravi.k@example.test` | **200** `{"id":2,"name":"Ravi Kumar","email":"ravi.k@example.test","bio":"Calculus, statistics and probability","tags":["math","statistics","probability"]}` |
| `PUT /api/listings/1` full state | **200** `{"id":1,...,"description":"Beginner exercises on lists, sets and maps","tags":["collections","java"],"ownerId":1}` |
| `PUT /api/profiles/2` with only `name` and `email` | **400** `Validation failed for object='tutorProfileReplaceRequest'. Error count: 2` (`bio`, `tags`) |
| `PATCH /api/profiles/1` `{"bio":"Teaches Java and OOP to beginners"}` | **200** `{"id":1,"name":"Asha Rao","email":"asha@example.test","bio":"Teaches Java and OOP to beginners","tags":["java"]}`: only `bio` changed |
| `PATCH /api/profiles/1` `{"name":null,"tags":null}` | **200** profile unchanged (explicit null = not supplied) |
| `PATCH /api/listings/1` `{"title":"Java collections drills"}` | **200** `{"id":1,"title":"Java collections drills","description":"Beginner exercises on lists, sets and maps","tags":["collections","java"],"ownerId":1}`: the other fields were kept |
| `PATCH /api/profiles/1` `{"name":"   "}` | **400** `name: must not be blank` |

### Lookups and errors

| Request | Result |
|---|---|
| `GET /api/profiles/search?tag=JaVa` (mixed case) | **200** `[Asha Rao]` |
| `GET /api/listings/search?tag=COLLECTIONS` (mixed case) | **200** `[listing 1]` |
| `GET /api/profiles/search?tag=jav` (partial tag) | **200** `[]` |
| `GET /api/listings/search?tag=python` (no results) | **200** `[]` |
| `POST /api/profiles` `{"name":"","email":"not-an-email","bio":"x"}` | **400** `errors`: `name` must not be blank, `email` must be a well-formed email address |
| `POST /api/listings` without `ownerId` | **400** `ownerId` must not be null |
| `POST /api/profiles` with malformed JSON | **400** `JSON parse error: ...` |
| `GET /api/profiles/abc` | **400** `Failed to convert value ... to required type 'java.lang.Long'` |
| `GET /api/profiles/search?tag=` / `GET /api/listings/search` | **400** blank tag / `Required parameter 'tag' is not present.` |
| `GET /api/profiles/999` | **404** `Tutor profile 999 not found` |
| `GET /api/listings/999`, `PATCH /api/listings/999` | **404** `Tutoring offer 999 not found` |
| `POST /api/listings` with `ownerId` 999 | **404** `Tutor profile 999 not found` |
| `POST /api/profiles` with email `ASHA@example.test` | **409** `Contact email asha@example.test is already used by another profile` |
| `PATCH /api/profiles/2` `{"email":"asha@example.test"}` | **409** `Contact email asha@example.test is already used by another profile` |
| `GET /api/listings/by-owner/1` (existing owner with listings) | **200** `[listing 1]` |
| `GET /api/listings/by-owner/2` (existing owner, no listings) | **200** `[]` |
| `GET /api/listings/by-owner/999` (unknown owner) | **404** `Tutor profile 999 not found` |

### Records survive a restart

After stopping and starting the application again, the data was still there:

```
GET /api/profiles
200 [{"id":1,"name":"Asha Rao","email":"asha@example.test","bio":"Teaches Java and OOP to beginners","tags":["java"]},
     {"id":2,"name":"Ravi Kumar","email":"ravi.k@example.test","bio":"Calculus, statistics and probability","tags":["math","statistics","probability"]}]

GET /api/listings/1
200 {"id":1,"title":"Java collections drills","description":"Beginner exercises on lists, sets and maps","tags":["collections","java"],"ownerId":1}
```

## Postman collection

Import `postman/peer-tutoring-exchange.postman_collection.json` into Postman. The `baseUrl` variable defaults to `http://localhost:8080`. Delete `data/`, start the application, and run folders 1–9 in order. The expected status code is in each request's name. The IDs (1, 2, 999) assume an empty database.
