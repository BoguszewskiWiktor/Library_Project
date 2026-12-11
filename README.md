# Library Management System

A console application for managing a small library: books, copies of books,
members and loans. Written in plain Java as a learning project, with a focus on
clean layered architecture, validation, automated testing and persistence with
JDBC and PostgreSQL.

**Current version: v0.6** (several copies of one book, late fees, PostgreSQL
persistence, unit and integration tests)

## Tech stack

- Java 21
- Maven
- PostgreSQL + JDBC (`org.postgresql:postgresql`)
- JUnit 5 (unit and integration tests)
- Maven Surefire (unit tests) and Failsafe (integration tests)
- No frameworks yet (objects are wired manually in `Main`)

## Features

- Add books (a new book starts with one copy) and add more copies later
- Register members
- Find a book by ISBN and search books by title or author
  (case-insensitive, surrounding spaces ignored)
- See how many copies of a book are free, and the state of every copy
- Borrow a book (a free copy is chosen automatically) and return a copy
- List active loans and full loan history of a member
  (returned loans show their return date)
- List overdue loans
- Late fees: calculated per loan, shown in loan listings and after returning
  a copy, with the total of a member's fees under the loan history
- List all books and all members
- Interactive console menu with readable error messages
- Data is stored in PostgreSQL and survives application restarts

## Console menu

```
1. Add book
2. List all books
3. Search books
4. Register member
5. List members
6. Borrow book
7. Return book
8. Show member's active loans
9. Show member's loan history
10. Show overdue loans
11. Add copies
12. Show copies of a book
0. Exit
```

- Books are listed with the number of free and all copies, for example
  `2/3 available`.
- A book is borrowed by ISBN; the application tells which copy was assigned.
- A book is returned by the id of the copy, for example `111-2`.

## Business rules

- A book (identified by ISBN) describes a title. A copy is one physical item of
  that title.
- Every copy has an id made of the ISBN and a number, for example `111-1`,
  `111-2`. The application assigns the numbers.
- A new book is added with at least one copy. More copies can be added later;
  numbering continues after the existing copies.
- A loan refers to a copy, not to a book.
- A book is available when at least one of its copies has no active loan.
  Borrowing picks the first free copy.
- A copy can have at most one active loan. A book can have several active
  loans at the same time (one per copy).
- A loan lasts 14 days.
- A member can have at most 5 active loans (returned loans do not count). The
  limit counts all loans, so several copies of one title count separately.
- A member can borrow more than one copy of the same title.
- A book is returned by the copy id.
- ISBN and member id must be unique.
- Required fields cannot be null or blank; the email must contain `@`.
- A loan is overdue when it is still active and the due date has passed.
- Late fee: 0.50 PLN for each day after the due date, capped at 25.00 PLN per
  loan (reached after 50 days).
- Returning a copy on the due date or earlier costs nothing.
- For an active loan the fee is counted up to today; for a returned loan it is
  counted up to the return date, so it stops growing after the return.
- Late fees do not block borrowing.

## Architecture

```
config       DatabaseConfig (loads a .properties file), ConnectionFactory
model        Book, BookCopy, Member (records with validation), Loan
util         Validation helpers
exception    LibraryException and its subclasses (unchecked)
repository   BookRepository, CopyRepository, MemberRepository,
             LoanRepository (interfaces)
             inMemory: in-memory implementations (used in unit tests)
             jdbc: JDBC implementations (PostgreSQL)
service      LibraryService - all business rules
ui           ConsoleUI, ConsoleInput, DemoData (optional sample data)
Main         assembles the objects and starts the UI
```

Dependencies point one way: `ui` -> `service` -> `repository` -> `model`.
The service depends only on repository interfaces, so the storage can be
replaced (memory, database) without changing business logic.

Data model:

```
Book 1 --- N BookCopy 1 --- N Loan N --- 1 Member
```

Design decisions:

- `Book`, `BookCopy` and `Member` are immutable records; `Loan` is a class
  because only its return date changes. `Loan` implements `equals` and
  `hashCode` by value.
- Book availability is derived from the active loans of its copies, not stored.
- A loan without a return date is active (`return_date IS NULL` in the
  database).
- The service chooses the copy and numbers the copies; the UI only asks and
  displays.
- Copy numbers are the count of existing copies plus one. This assumes copies
  are never removed (removing copies is not supported yet).
- Late fees are derived from the loan dates and are not stored in the
  database. Amounts use `BigDecimal` (created from text, two decimal places),
  never `double`. The calculation takes the reference date as a parameter, so
  it can be tested with fixed dates.
- Repositories never return `null` (they use `Optional` and empty lists) and
  return unmodifiable lists.
- Business errors are reported with custom unchecked exceptions
  (`BookNotFoundException`, `BookAlreadyExistsException`,
  `BookNotAvailableException`, `CopyNotFoundException`,
  `MemberNotFoundException`, `MemberAlreadyExistsException`,
  `LoanNotFoundException`, `LoanLimitExceededException`, `StorageException`).
  The UI catches them and prints a message. Database errors are wrapped in
  `StorageException` with the original cause.
- JDBC repositories use `PreparedStatement` with parameters and
  try-with-resources. One connection is opened per operation (created by
  `ConnectionFactory`); there is no connection pool and no transactions yet.
- The database also enforces the rules: foreign keys, `CHECK` constraints and
  a partial unique index that allows only one active loan per copy.

Known limitations:

- There are no transactions yet. Adding a book with several copies is a series
  of separate writes, so a failure in the middle can leave a book with fewer
  copies than requested.
- If two users borrow the last free copy at the same moment, the database
  rejects the second loan (partial unique index), but the application reports
  it as a general storage error.
- Copies cannot be removed or marked as damaged or lost.

Both limitations are planned to be addressed in later versions (see roadmap).

## Database setup

1. Create a PostgreSQL database named `library` (UTF-8 encoding).
2. Run the schema script `src/main/resources/schema.sql` (creates the tables
   `books`, `book_copies`, `members` and `loans`).
3. Copy `src/main/resources/database.properties.example` to
   `src/main/resources/database.properties` and fill in your values:

   ```
   db.url=jdbc:postgresql://localhost:5432/library
   db.username=your_user
   db.password=your_password
   ```

`database.properties` contains credentials and is ignored by Git. Only the
`.example` template is committed.

### Upgrading an existing v0.5 database

`schema.sql` describes the schema for a new, empty database. A database created
with v0.5 contains data and has to be migrated with
`db/migration_v0.6.sql`:

- creates `book_copies` and one copy (`<isbn>-1`) for every existing book,
- adds `loans.copy_id`, fills it from the old `loans.isbn`,
- replaces the unique index on active loans (per ISBN) with one per copy,
- drops `loans.isbn`.

Make a backup first, try the script on a copy of the database, and run the
steps one at a time, checking the data after each step.

## Running the application

1. Open the project in IntelliJ IDEA (JDK 21).
2. Make sure the database is set up as described above.
3. Run the `Main` class.
4. Use the numbered menu in the console.

Optional sample data (books with several copies, members and loans, including
overdue ones) can be loaded with `DemoData` (see `Main`). Load it only into an
empty database.

## Tests

### Unit tests (no database needed)

Written with JUnit 5 and run by Maven Surefire. They cover:

- `Loan`, `Book`, `BookCopy`, `Member`: construction, validation, `isActive`,
  `isOverdue`, `overdueDays`, `makeReturn`, equality
- `InMemoryBookRepository`, `InMemoryCopyRepository`,
  `InMemoryMemberRepository`, `InMemoryLoanRepository`: saving, searching,
  filtering active loans, `update`, ordering, unmodifiable results, several
  active loans of one book
- `LibraryService`: registration, search, adding books and copies (numbering),
  availability per book and per copy, borrowing (choice of the copy, loan
  limit, returned loans, unavailable books), returning by copy id, reports,
  late fees and the total fees of a member, error cases

Tests use fresh in-memory repositories for every test and fixed dates, so
they are deterministic.

```
mvn test
```

### Integration tests (need a test database)

Classes named `*IT` test the JDBC repositories against a real PostgreSQL
database and are run by Maven Failsafe. They cover saving and reading back
all fields (including dates, `NULL` return dates and Polish characters),
ordering, filtering of active loans, `update`, and the database constraints
(duplicate keys, foreign keys, one active loan per copy, several copies of one
book borrowed at the same time).

Setup:

1. Create a separate database named `library_test` (UTF-8) and run
   `schema.sql` in it.
2. Copy `src/test/resources/database-test.properties.example` to
   `src/test/resources/database-test.properties` and fill in your values.

The test helper `TestDatabase` refuses to run unless the database name ends
with `_test`, and it clears all tables before every test (in foreign key
order: loans, book copies, members, books), so the integration tests can never
touch the main `library` database.

Run unit and integration tests together:

```
mvn verify
```

Both commands require JDK 21.

## Roadmap

- [x] v0.1 - console application with in-memory storage, manual test scenarios
- [x] v0.2 - unit tests with JUnit 5
- [x] v0.3 - PostgreSQL persistence with JDBC
- [x] v0.4 - integration tests for the JDBC repositories
- [x] v0.5 - late fees
- [x] v0.6 - several copies of one book
- [ ] v0.7 - JDBC transactions
- [ ] v0.8 - streams in search and reports
- [ ] v0.9 - copy status, withdrawing and removing copies
- [ ] v0.10 - reservations
- [ ] v0.11 - stored late fees and payments
- [ ] v0.12 - roles (librarian and reader)
- [ ] Later: Spring Boot, logging, additional test libraries
