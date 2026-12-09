# Reading Tracker

A web application that replaces a reading log kept in a Word document: authors, books and
readings as structured data, with consistent input and a sortable reading log.

Semester assignment for **Full Stack Web Development** (UNIFAL-MG), Prof. Rodrigo Martins Pagliares.

- **Delivery 1 – Frontend** (tag `delivery-1`): vanilla HTML, CSS and JavaScript, data in `localStorage`.
- **Delivery 2 – Full stack** (tag `delivery-2`): Spring Boot REST API with an H2 database stored in a
  file, and the Delivery 1 frontend served by Spring Boot and integrated with the API.

## Team members

| Name | Student ID |
|---|---|
| Gabriel Henrique Silva Pereira | 2025.1.08.036 |
| Pedro Gustavo da S. Fernandes | 2026.1.08.039 |

The team composition is the same as in Delivery 1.

## Video (Delivery 2)

**Video:** _link added before the `delivery-2` tag_

## How to run

**Requirement:** Java 21 or newer (developed with **Java 21**). Nothing else needs to be installed:
the Maven Wrapper downloads Maven on the first run.

1. Clone the repository and enter the folder:
   ```bash
   git clone https://github.com/gabrielhsp-sys/reading-tracker.git
   cd reading-tracker
   ```
2. Start the application with one command:
   - Linux / macOS: `./mvnw spring-boot:run`
   - Windows: `mvnw.cmd spring-boot:run`
3. Open <http://localhost:8080>.

On the **first run** the database is empty, so the application loads `src/main/resources/seed.json`
(27 countries, 101 authors, 135 themes, 143 books, 143 readings). The data is kept in the file
database `./data/readingtracker.mv.db`, so every change survives a restart, and the seed is never
loaded again. **Reset data** (top right) deletes all data and loads the seed again.

To start over from an empty database (IDs from 1 again): stop the application, delete the `data/`
folder and run it again.

**H2 console (optional):** <http://localhost:8080/h2-console>, JDBC URL
`jdbc:h2:file:./data/readingtracker`, user `sa`, empty password.

### Tests (optional)

```bash
./mvnw test     # REST API tests (Spring Boot test starter, in-memory database)
node --test     # frontend tests: Section 4 rules, log ordering, store.js against a fake fetch (Node 22+)
```

Every push to `main` also runs both suites on GitHub Actions, starts the application, and checks
that a record created before a restart is still there after it.

## Requirement checklist

### Core (mandatory)

| ID | Requirement | Status | Where to see it |
|---|---|---|---|
| FR-01 | Manage authors | Implemented | **Authors**: create, view (click a name), edit, delete. Deleting an author linked to books is refused by the API with `409` and the message names the books ("Author is linked to 2 books: …"). |
| FR-02 | Manage books | Implemented | **Books**: create, view, edit, delete. Authors and themes are chosen from existing records; a new theme can be created on the spot from the book form (`POST /api/themes`; a repeated name, ignoring case, is a `409`). |
| FR-03 | Manage readings | Implemented | Book page → **Add reading**, Edit, Delete. **New book** has an optional *First reading* section, so one Save creates the book and its reading (e.g. a wishlist entry). Deleting a book asks for confirmation stating how many readings will be deleted; the API deletes the book and its readings. |
| FR-04 | Status workflow | Implemented | Reading form: the five statuses; Read requires a year read; leaving Want to read clears the priority and keeps recommendation and notes; moving to a status that does not allow year read or grade asks for confirmation before clearing them. The API rejects any reading that breaks these rules. |
| FR-05 | Reading log | Implemented | **Reading log**: title, authors, status, year read, grade; click a column header to sort (again to reverse). Missing values show as "-" and sort after filled values. Default: year read (most recent first), then ID ascending. |
| FR-06 | Validation | Implemented | Every Section 4 rule is checked in the form (message next to the field) **and again on the server**. A rejected request returns `400` with one message per field, and the form shows each one next to its field. |
| FR-07 | Seed data | Implemented | Seed loaded by a `CommandLineRunner` only when the database is empty; data survives an application restart; **Reset data** calls `POST /api/reset`, which deletes all data and loads the seed again. |

### Optional (not graded)

| ID | Requirement | Status |
|---|---|---|
| FR-08 | Filters and search | Implemented (frontend): filters by status, year read, author, form and theme, plus search by title or author name (partial, case- and accent-insensitive). |
| FR-09 | Wishlist | Implemented (frontend): readings with status Want to read, sorted by priority, with who recommended each book. |
| FR-18 | DTOs and global error handling | Implemented: requests and responses use DTO records (`web/dto`), mapped by a static `from(...)` method; every error is handled in one `@RestControllerAdvice` (`GlobalExceptionHandler`) with the `{status, message, errors}` format. |
| FR-10 – FR-17 | | Not implemented. |

## REST API

Base path `/api`. Request and response bodies use the shapes of `seed.json` (a book refers to its
authors and themes by `authorIds` and `themeIds`). Dates are `YYYY-MM-DD`; publication years are
negative for BC.

| Method | Path | Purpose | Success |
|---|---|---|---|
| GET | `/api/authors` | List authors | 200 |
| POST | `/api/authors` | Create an author | 201 |
| GET | `/api/authors/{id}` | Read one author | 200 |
| PUT | `/api/authors/{id}` | Update an author | 200 |
| DELETE | `/api/authors/{id}` | Delete an author (409 if linked to a book) | 204 |
| GET | `/api/books` | List books | 200 |
| POST | `/api/books` | Create a book | 201 |
| GET | `/api/books/{id}` | Read one book | 200 |
| PUT | `/api/books/{id}` | Update a book | 200 |
| DELETE | `/api/books/{id}` | Delete a book and its readings | 204 |
| GET | `/api/books/{id}/readings` | List a book's readings | 200 |
| POST | `/api/books/{id}/readings` | Add a reading to a book | 201 |
| GET | `/api/readings` | List all readings (reading log) | 200 |
| GET | `/api/readings/{id}` | Read one reading | 200 |
| PUT | `/api/readings/{id}` | Update a reading | 200 |
| DELETE | `/api/readings/{id}` | Delete a reading | 204 |
| GET | `/api/themes` | List themes | 200 |
| POST | `/api/themes` | Create a theme (409 if the name exists) | 201 |
| GET | `/api/countries` | List countries (fixed list) | 200 |
| POST | `/api/reset` | Delete all data and load the seed again | 204 |

`POST` answers `201 Created` with a `Location` header and the saved record. Errors use one format:
`400` (validation, one entry per field), `404` (record not found) and `409` (conflict), the last two
with an empty `errors` list.

### Authors

```http
POST /api/authors
Content-Type: application/json

{ "name": "Ursula K. Le Guin", "countryId": 5, "birthDate": "1929-10-21", "deathDate": "2018-01-22" }
```

```http
HTTP/1.1 201 Created
Location: /api/authors/102

{ "id": 102, "name": "Ursula K. Le Guin", "countryId": 5, "birthDate": "1929-10-21", "deathDate": "2018-01-22" }
```

Deleting an author linked to books:

```http
DELETE /api/authors/4

HTTP/1.1 409 Conflict
{ "status": 409, "message": "Author is linked to 6 books: Noites Brancas, The Brothers Karamazov, …", "errors": [] }
```

### Books

```http
POST /api/books
Content-Type: application/json

{ "title": "The Left Hand of Darkness", "authorIds": [102], "publicationYear": 1969,
  "form": "Novel", "mode": "Prose", "content": "Fiction", "themeIds": [16, 17] }
```

```http
HTTP/1.1 201 Created
Location: /api/books/144

{ "id": 144, "title": "The Left Hand of Darkness", "authorIds": [102], "publicationYear": 1969,
  "form": "Novel", "mode": "Prose", "content": "Fiction", "themeIds": [16, 17] }
```

### Readings

```http
POST /api/books/144/readings
Content-Type: application/json

{ "status": "Want to read", "priority": "High", "recommendedBy": "Pedro" }
```

```http
HTTP/1.1 201 Created
Location: /api/readings/144

{ "id": 144, "bookId": 144, "status": "Want to read", "yearRead": null, "grade": null,
  "recommendedBy": "Pedro", "priority": "High", "notes": null }
```

A reading that breaks the rules:

```http
PUT /api/readings/144
Content-Type: application/json

{ "status": "Read", "grade": 7.3, "priority": "High" }
```

```http
HTTP/1.1 400 Bad Request

{ "status": 400, "message": "Validation failed", "errors": [
    { "field": "yearRead", "message": "Year read is required when status is Read" },
    { "field": "grade", "message": "Grade must be between 0.0 and 10.0 in steps of 0.5" },
    { "field": "priority", "message": "Priority is only allowed when status is Want to read" } ] }
```

## Rules as implemented

Section 4 of the statement is the source of truth; the same rules run in the browser
(`js/validation.js`) and on the server (the services).

- **Author** – name required and unique ignoring case (surrounding spaces ignored; a repeated name is
  a `409`); nationality from the fixed country list of the seed; birth date not in the future; death
  date after the birth date and not in the future.
- **Book** – title required; zero or more authors chosen from existing authors; publication year a
  whole number, not in the future, negative for BC, `0` rejected; form, mode and content from the
  lists of Section 4; zero or more themes, existing or created on the spot, no duplicates. Changing
  the publication year is refused if a reading of the book would then have an earlier year read.
- **Reading** – status from the list; year read required for Read, optional for Abandoned, empty
  otherwise, not in the future and not earlier than the book's publication year; grade from 0.0 to
  10.0 in steps of 0.5, only for Read or Abandoned; priority Low/Medium/High only for Want to read;
  recommended by and notes are free text.
- **Missing values** are always shown as `-`, never as `null`, `undefined` or `NaN`.

## Project structure

```
pom.xml, mvnw, mvnw.cmd, .mvn/           Maven project and wrapper (Spring Boot 4.0, Java 21)
src/main/java/br/edu/unifalmg/readingtracker/
  ReadingTrackerApplication.java         entry point
  domain/                                JPA entities (Country, Author, Theme, Book, Reading) and controlled values
  repository/                            one Spring Data JpaRepository per entity (data access)
  service/                               business rules and validation of Section 4
  web/                                   REST controllers (HTTP only, no business rules)
  web/dto/                               request and response records (the JSON shapes of seed.json)
  web/error/                             error format and @RestControllerAdvice
  seed/                                  seed.json reader, first-run loader and reset
src/main/resources/
  application.properties                 H2 file database, JPA, H2 console
  seed.json                              instructor-provided seed data (unchanged)
  static/                                the Delivery 1 frontend (index.html, css/, js/)
    js/store.js                          the only frontend module that changed: it now calls the API with fetch
src/test/java/                           REST API tests
src/test/js/                             frontend tests (node:test)
```

## Libraries and external resources

- Spring Boot 4.0: Spring Web MVC, Spring Data JPA, H2 database and the H2 console module, Spring Boot
  test starter (all allowed by Section 3).
- Google Fonts (Source Serif 4 and Public Sans).
- No frontend framework, library, build tool or npm package.

## Notes on the seed data

`seed.json` is used exactly as provided. Its counts are 27 countries, 101 authors, **135** themes,
143 books and 143 readings (115 Read, 12 Paused, 16 Want to read). The *Seed_Data_Guide* lists 132
themes; the application uses the file as it is. Seed IDs are not copied: the database generates the
IDs, so after **Reset data** the same records come back with new, higher IDs (Section 7).

## AI usage statement

| Tool | Used for | Parts affected |
|---|---|---|
| Claude Code (Anthropic) | Generated the code, the tests and this README for both deliveries, from the assignment statement and the team's instructions; also ran the frontend tests | All files in the repository (except `seed.json`, provided by the instructor) |
| Claude Code (Anthropic) | Recorded the screen capture of the Delivery 2 video (an automated run of the real application); the narration is the team's | The Delivery 2 video |

Every team member is responsible for understanding and being able to explain any part of this code (Section 10).
